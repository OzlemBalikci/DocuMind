# DocuMind — User Service

**User management microservice for the DocuMind platform.**

User Service is responsible for user profile management, quota operations, account deletion workflows, and event-driven communication between microservices.

Built with Java 21 and Spring Boot, it combines transactional data management, secure service-to-service communication, and reliable asynchronous event processing.

---

## Architecture

The service follows a layered architecture and integrates with PostgreSQL, RabbitMQ, and Keycloak.

<p align="center">
  <img src="docs/architecture.webp" alt="User Service Architecture" width="700"/>
</p>

### Architecture Principles

- **Layered Architecture:** Separation of controllers, business logic, and data access.
- **Independent Security Validation:** Each microservice validates incoming JWTs independently.
- **Database Ownership:** User Service exclusively owns its PostgreSQL database.
- **Asynchronous Communication:** RabbitMQ enables event-driven communication.
- **Transactional Messaging:** Outbox Pattern ensures consistency between database transactions and event publishing.

---

## Tech Stack

| Technology | Purpose |
|---|---|
| Java 21 | Programming language |
| Spring Boot 4.1.1 | Application framework |
| Spring Security | Authentication and authorization |
| OAuth2 / OIDC | Identity and access management |
| Keycloak | Identity Provider |
| PostgreSQL | Relational database |
| Spring Data JPA | Persistence layer |
| RabbitMQ | Message broker |
| Flyway | Database migrations |
| Micrometer | Application metrics |
| OpenTelemetry | Distributed tracing |
| Maven | Build and dependency management |

---

## Package Structure

```text
com.documind.user
├── config/
│   ├── SecurityConfig
│   ├── RabbitMQConfig
│   └── KeycloakProperties
│
├── controller/
│   ├── UserController
│   └── InternalQuotaController
│
├── domain/
│   ├── entity/
│   │   ├── UserProfile
│   │   ├── OutboxEvent
│   │   └── QuotaOperation
│   ├── enums/
│   │   ├── OutboxStatus
│   │   ├── OutboxEventType
│   │   └── QuotaOperationType
│   └── repository/
│
├── dto/
│   ├── request/
│   └── response/
│
├── exception/
│
├── keycloak/
│   ├── KeycloakAdminClient
│   └── ServiceTokenProvider
│
├── messaging/
│   ├── consumer/
│   │   └── ProfileSyncConsumer
│   ├── event/
│   └── publisher/
│
├── outbox/
│   ├── handler/
│   ├── relay/
│   └── reconciler/
│
└── service/
    ├── IProfileService
    ├── IQuotaService
    └── impl/
```

---

## API Endpoints

### Public Endpoints

Requires a valid authenticated user token.

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/users/me` | Retrieves or creates the current user's profile. |
| `DELETE` | `/api/users/me` | Initiates account deletion. Returns `202 Accepted`. |

### Admin Endpoints

Requires the `ADMIN` role.

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/users` | Retrieves paginated user profiles. |

### Internal Endpoints

Requires the `SERVICE` role and the corresponding OAuth2 scope.

| Method | Endpoint | Required Scope |
|---|---|---|
| `POST` | `/internal/profiles/{id}/quota/consume` | `quota:consume` |
| `POST` | `/internal/profiles/{id}/quota/release` | `quota:release` |

---

## Key Design Patterns

### 1. Transactional Outbox Pattern

Ensures consistency between database transactions and asynchronous message publishing.

**Reliability mechanisms:**

- At-least-once delivery.
- Exponential backoff retry strategy.
- Retry progression: `2s → 4s → 8s → ... → 300s`.
- Dead event detection after 10 unsuccessful attempts.
- Automatic recovery of stuck `PROCESSING` events.
- Stuck event detection after 10 minutes.
- RabbitMQ publisher confirms.

**Event lifecycle:**

```text
PENDING → PROCESSING → PROCESSED
              |
              ├── Retry → PENDING
              |
              └── Max Attempts → DEAD
```

Consumers must implement idempotent processing because message delivery is at-least-once, not exactly-once.

### 2. Idempotent Quota Operations

Quota operations use unique `operation_id` values to prevent duplicate execution.

- Unique operation identifiers.
- Duplicate operation detection.
- Atomic quota updates.
- PostgreSQL `ON CONFLICT DO NOTHING`.
- Transactional persistence of quota changes and operation records.

### 3. Race-Safe Profile Creation

Concurrent profile creation requests are coordinated using PostgreSQL advisory transaction locks.

Combined with `INSERT ... ON CONFLICT DO NOTHING`, this prevents duplicate profile creation for the same user.

### 4. Scope-Based Service Authorization

Internal endpoints enforce both role-based and scope-based authorization.

| Authority | Permission |
|---|---|
| `SERVICE` | Access to authorized internal endpoints |
| `quota:consume` | Consume user quota |
| `quota:release` | Release user quota |
| `ADMIN` | Administrative user operations |
| `USER` | Authenticated user operations |

Service-to-service authentication uses OAuth2 Client Credentials.

---

## Event-Driven Communication

User Service publishes domain events to notify other microservices about user lifecycle changes.

| Event | Routing Key | Trigger |
|---|---|---|
| `USER_CREATED` | `user.created` | Initial profile creation |
| `USER_UPDATED` | `user.updated` | Profile information changes |
| `USER_DELETED` | `user.deleted` | Account deletion workflow completion |

All outgoing events are persisted in the Outbox before being published to RabbitMQ.

---

## Profile Synchronization

User profile data is synchronized through two complementary mechanisms.

**Pull-Based Synchronization**

When `GET /api/users/me` is requested:

1. Extract user information from validated JWT claims.
2. Retrieve or create the corresponding profile.
3. Compare JWT claims with stored profile data.
4. Update changed fields.
5. Persist a `USER_UPDATED` event when necessary.

**Push-Based Synchronization**

Keycloak events are forwarded through the messaging infrastructure and processed by `ProfileSyncConsumer`.

This allows User Service to react to identity-related changes asynchronously.

---

## Account Deletion Workflow

Account deletion is implemented as an asynchronous workflow.

### Request Phase

```text
User → DELETE /api/users/me
  → Re-authentication check (5 min)
  → OutboxEvent(USER_DELETED) persisted
  → 202 Accepted returned
```

### Asynchronous Processing Phase

```text
Outbox Relay
  → Disable Keycloak User
  → Terminate Keycloak Sessions
  → Delete Keycloak User
  → Delete Local Profile
  → Publish USER_DELETED to RabbitMQ
  → Downstream Services notified
```

The workflow uses retry and recovery mechanisms to handle temporary failures during external service interactions.

---

## Configuration

### Environment Variables

| Variable | Default | Description |
|---|---|---|
| `KEYCLOAK_ISSUER` | `http://localhost:8180/realms/documind` | Keycloak issuer URI |
| `KEYCLOAK_AUDIENCE` | `documind-api` | Expected JWT audience |
| `KEYCLOAK_USER_SERVICE_CLIENT_ID` | `user-service-admin` | Admin client ID |
| `KEYCLOAK_USER_SERVICE_CLIENT_SECRET` | — | Admin client secret |

### Application Properties

| Property | Default | Description |
|---|---|---|
| `app.account.reauth-max-age` | `5m` | Maximum authentication age |
| `app.account.default-quota-limit` | `100` | Default user quota |
| `app.outbox.poll-interval` | `2s` | Outbox polling interval |
| `app.outbox.batch-size` | `20` | Maximum events per cycle |
| `app.outbox.max-attempts` | `10` | Maximum retry attempts |
| `app.outbox.reconcile-interval` | `30s` | Reconciliation interval |
| `app.outbox.stuck-after` | `10m` | Stuck event timeout |

**Security:** Never commit production credentials or secrets to version control. Use environment variables or a dedicated secrets management solution.

---

## Database Migrations

Flyway manages database schema evolution through versioned SQL migration scripts.

| Migration | Description |
|---|---|
| `V1` | Creates `user_profiles` table |
| `V2` | Creates `outbox_events` table |
| `V3` | Creates `quota_operations` table and outbox indexes |
| `V4` | Splits `full_name` into `first_name` and `last_name` |

---

## Running Locally

### Prerequisites

- Java 21
- Docker and Docker Compose
- Maven or Maven Wrapper

### 1. Start Infrastructure

```bash
docker compose up -d
```

| Service | Port |
|---|---:|
| PostgreSQL | `5435` |
| RabbitMQ | `5672` |
| Keycloak | `8180` |

### 2. Build and Run

```bash
./mvnw clean install
./mvnw spring-boot:run -pl user-service
```

The service starts on:

```text
http://localhost:8081
```

### 3. Run Tests

```bash
./mvnw test -pl user-service
```

### 4. Obtain an Access Token

For local testing, use a configured Keycloak test client:

```bash
curl -X POST \
  "http://localhost:8180/realms/documind/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=documind-test" \
  -d "username=<email>" \
  -d "password=<password>" \
  -d "grant_type=password"
```

> The password grant is intended only for local testing when Direct Access Grants are enabled. Production clients should use Authorization Code Flow with PKCE.

### 5. API Documentation

Swagger UI:

[http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html)

---

## Observability

User Service integrates Micrometer and OpenTelemetry to support distributed system observability.

- Application metrics.
- Distributed tracing.
- Request execution visibility.
- Asynchronous message processing monitoring.
- Cross-service troubleshooting.

---

## Engineering Principles

- **Separation of Concerns:** Clear boundaries between presentation, business, persistence, and integration layers.
- **Database Ownership:** Each microservice owns its data.
- **Transactional Consistency:** Business changes and outbox events are persisted atomically.
- **Idempotency:** Duplicate requests and message deliveries do not produce duplicate business effects.
- **Least Privilege:** Internal APIs enforce explicit service roles and scopes.
- **Event-Driven Communication:** RabbitMQ enables asynchronous service integration.
- **Resilience:** Retry, backoff, and reconciliation mechanisms improve reliability.
- **Schema Evolution:** Flyway provides version-controlled database migrations.

---

<p align="center">
  <strong>DocuMind — Secure. Scalable. Event-Driven.</strong>
</p>

<p align="center">
  Part of the DocuMind microservices platform.
</p>

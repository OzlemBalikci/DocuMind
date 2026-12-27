# User Service

Documind platformunun kullanıcı yönetim servisi. Profil oluşturma, kota yönetimi, hesap silme ve event-driven iletişim altyapısını sağlar.

## Tech Stack

- **Java 21**, **Spring Boot 4.1.1**
- **PostgreSQL** — profil, kota ve outbox verileri
- **RabbitMQ** — event-driven servisler arası iletişim
- **Keycloak** — kimlik doğrulama ve yetkilendirme (OAuth2 / OpenID Connect)
- **Flyway** — veritabanı migration yönetimi
- **Micrometer + OpenTelemetry** — distributed tracing

## Architecture

```
┌──────────────┐       JWT         ┌──────────────┐
│  API Gateway │  ───────────────► │ User Service  │
└──────────────┘                   │              │
                                   │  Controller  │
                                   │  Service     │
                                   │  Repository  │
                                   └──────┬───────┘
                                          │
                          ┌───────────────┼───────────────┐
                          ▼               ▼               ▼
                    ┌───────────┐  ┌───────────┐  ┌───────────┐
                    │PostgreSQL │  │ RabbitMQ  │  │ Keycloak  │
                    └───────────┘  └───────────┘  └───────────┘
```

## Package Structure

```
com.documind.user
├── config/                  # RabbitMQ, OAuth2 Client, Keycloak properties
├── controller/              # REST endpoints (UserController, InternalQuotaController)
├── domain/
│   ├── entity/              # JPA entities (UserProfile, OutboxEvent, QuotaOperation)
│   ├── enums/               # OutboxStatus, OutboxEventType, QuotaOperationType
│   └── repository/          # Spring Data JPA repositories
├── dto/
│   ├── request/             # Request DTOs
│   └── response/            # Response DTOs
├── exception/               # Service-specific error codes and exceptions
├── keycloak/                # Keycloak Admin REST API client
├── messaging/
│   ├── consumer/            # RabbitMQ listeners (ProfileSyncConsumer)
│   ├── event/               # Incoming event models
│   └── publisher/           # RabbitMQ publisher with confirm
├── outbox/
│   ├── handler/             # Event type handlers (Created, Updated, Deleted)
│   ├── relay/               # Scheduled outbox polling (every 2s)
│   └── reconciler/          # Stuck event recovery (every 30s)
└── service/                 # Business logic
```

## API Endpoints

### Public (Authenticated)

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/users/me` | Get or create current user profile |
| `DELETE` | `/api/users/me` | Request account deletion (202 Accepted) |

### Admin (ADMIN role required)

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/users` | List all user profiles (paginated) |

### Internal (SERVICE role + scope required)

| Method | Path | Scope |
|--------|------|-------|
| `POST` | `/internal/profiles/{id}/quota/consume` | `quota:consume` |
| `POST` | `/internal/profiles/{id}/quota/release` | `quota:release` |

## Key Design Patterns

### Outbox Pattern

Veritabanı ve mesaj broker arasında tutarlılık sağlar. Event'ler önce `outbox_events` tablosuna yazılır (aynı transaction), ardından `OutboxRelay` tarafından RabbitMQ'ya gönderilir.

- **At-least-once delivery** garantisi
- **Exponential backoff** retry (2s → 4s → 8s → ... → max 300s)
- **Dead event** detection (10 başarısız denemeden sonra)
- **Stuck recovery** via `OutboxReconciler` (10 dakika sonra)

### Idempotent Quota Operations

`quota_operations` tablosunda `operation_id` ile tekrar eden istekler engellenir. `ON CONFLICT DO NOTHING` ile aynı işlem iki kez çalıştırılmaz.

### Race-safe Profile Creation

`pg_advisory_xact_lock` ile aynı kullanıcı için eşzamanlı profil oluşturma istekleri sıralanır.

### Scope-based Service Authorization

Internal endpoint'ler hem `SERVICE` rolü hem ilgili OAuth2 scope'u gerektirir:
- `quota:consume` — kota düşme yetkisi
- `quota:release` — kota iade yetkisi

## Event Types

| Event | Routing Key | Trigger |
|-------|-------------|---------|
| `USER_CREATED` | `user.created` | İlk giriş (profil oluşturma) |
| `USER_UPDATED` | `user.updated` | Profil bilgisi değişikliği |
| `USER_DELETED` | `user.deleted` | Hesap silme isteği |

## Profile Sync

Kullanıcı profilleri iki mekanizma ile senkronize edilir:

1. **Pull-based** — `GET /me` çağrısında JWT claim'leri ile DB karşılaştırılır, farklılık varsa güncellenir
2. **Push-based** — Keycloak event'leri `ProfileSyncConsumer` tarafından dinlenir ve profil güncellenir

## Account Deletion Flow

```
User → DELETE /api/users/me
  → Re-authentication check (5 min)
  → OutboxEvent(USER_DELETED) yazılır
  → 202 Accepted döner

OutboxRelay (async):
  → Keycloak: disable → logout → delete
  → DB: profile delete
  → RabbitMQ: user.deleted event publish
```

## Configuration

### Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `KEYCLOAK_ISSUER` | `http://localhost:8180/realms/documind` | Keycloak issuer URI |
| `KEYCLOAK_AUDIENCE` | `documind-api` | Expected JWT audience |
| `KEYCLOAK_USER_SERVICE_CLIENT_ID` | `user-service-admin` | Keycloak admin client ID |
| `KEYCLOAK_USER_SERVICE_CLIENT_SECRET` | `local-dev-...` | Keycloak admin client secret |

### Application Properties

| Property | Default | Description |
|----------|---------|-------------|
| `app.account.reauth-max-age` | `5m` | Max age for re-authentication |
| `app.account.default-quota-limit` | `100` | Default quota for new users |
| `app.outbox.poll-interval` | `2s` | Outbox relay polling interval |
| `app.outbox.batch-size` | `20` | Max events per relay cycle |
| `app.outbox.max-attempts` | `10` | Max retry attempts before DEAD |
| `app.outbox.reconcile-interval` | `30s` | Stuck event check interval |
| `app.outbox.stuck-after` | `10m` | Time before PROCESSING is considered stuck |

## Database Migrations

| Version | Description |
|---------|-------------|
| `V1` | `user_profiles` table |
| `V2` | `outbox_events` table |
| `V3` | `quota_operations` table and outbox indexes |
| `V4` | Split `full_name` into `first_name` / `last_name` |

## Running Locally

### Prerequisites

```bash
docker compose up -d   # PostgreSQL (5435), RabbitMQ (5672), Keycloak (8180)
```

### Build & Run

```bash
./mvnw spring-boot:run -pl user-service
```

Service starts on port **8081**.

### Test

```bash
./mvnw test -pl user-service
```

### Get Token

```bash
curl -s -X POST "http://localhost:8180/realms/documind/protocol/openid-connect/token" \
  -d "client_id=documind-test" \
  -d "username=<email>" \
  -d "password=<password>" \
  -d "grant_type=password"
```

### API Docs

Swagger UI: `http://localhost:8081/swagger-ui.html`

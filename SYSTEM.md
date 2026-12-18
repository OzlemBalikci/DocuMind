# DocuMind — agent brief

Bu dosya başka bir coding agent içindir. Ürünü, çalışan kodu, henüz bağlanmamış hazırlığı ve değiştirilmemesi gereken kuralları aynı yerde tutar. Tahmin etme. Bir sınıf burada yoksa repoda da yoktur. Bir akış "hazır" ise tablo, entity veya metot vardır ama onu çağıran HTTP ucu yoktur.

Kök: `C:\Users\Asus\Desktop\Spring Projects\backend`. Maven group `com.documind`, artifact `backend`, sürüm `0.0.1-SNAPSHOT`. Java 21. Spring Boot `4.1.1`. Spring Cloud `2025.1.3`. Paket kökü `com.documind`.

## Ürün

DocuMind, kullanıcının kendi belgelerine dayanan bir asistan backend'idir. Kimlik Keycloak'tadır. Belge baytları MinIO'da, metadata ve 768 boyutlu embedding `document_db` içindedir. Sohbet `chat_db` içindedir. Kota ve hesap silme `user_db` içindedir. İstemci yalnızca gateway'e gelir.

Hedef akış şudur: kullanıcı belge yükler, worker metni parçalar ve embedding yazar, kullanıcı soru sorar, arama yalnızca o kullanıcının `READY` belgelerinden parça döner, cevap citation ile saklanır, kota düşer. Bu akışın parçaları şemada ve bazı sınıflarda durur. Uçtan uca bağlı değildir. Aşağıdaki durum tablosu bağlayıcıdır.

## Durum tablosu

| Parça | Durum | Nerede |
| --- | --- | --- |
| Gateway proxy `/api/users`, `/api/documents`, `/api/chat` | Çalışıyor | `gateway/.../config/RouteConfig.java` |
| JWT issuer + audience doğrulama | Çalışıyor | Boot property `spring.security.oauth2.resourceserver.jwt.*` |
| Profil oluşturma, admin liste, hesap silme isteği | Çalışıyor | `user-service` |
| Outbox relay ve downstream purge | Çalışıyor | `user-service/.../outbox`, `.../deletion/DeletionSteps.java` |
| Kota consume / release | Çalışıyor, yalnızca `/internal` | `InternalQuotaController` |
| Belge listeleme ve tekil okuma | Çalışıyor | `document-service/.../web/DocumentController.java` |
| Belge yükleme ve silme | İmza var, implementasyon yok | `DocumentService.java` yalnızca interface |
| `document.uploaded` yayınlama | Sınıf var, çağıran yok | `DocumentEventPublisher` |
| Ingestion | Kuyruğu dinler, gövdeyi loglar | `DocumentUploadedListener` |
| pgvector arama sorgusu | SQL hazır, çağıran servis yok | `DocumentChunkRepository.searchByUser` |
| Sohbet listeleme | Çalışıyor | `ConversationController` |
| Soru sorma, LLM, citation yazma | Yok | Entity ve `Message.create` var |
| WebFlux | Yok | Gateway ve servisler servlet MVC |
| OpenTelemetry | Yok | İz `X-Correlation-Id` |

## Derleme notu

`com.documind.platform.messaging` paketi `common-core` içindedir. Üç sınıf: `DocumentQueues` (kuyruk adı `document.uploaded`), `DocumentUploadedEvent(UUID documentId, UUID ownerId)` ve `UserDeletedEvent(UUID userId)`. Publisher bu alanları Jackson ile JSON string yapıp `RabbitTemplate.convertAndSend(queue, body)` çağırır.

## Repo haritası

```
backend/
├── pom.xml                          reaktör, dependencyManagement
├── docker-compose.yml
├── Dockerfile                       MODULE arg ile tek servis imajı
├── .github/workflows/backend.yml    ./mvnw verify
├── platform-common/
│   ├── common-core/
│   ├── common-security/
│   └── common-web/
├── user-service/          :8081  db user_db
├── document-service/      :8082  db document_db
├── chat-service/          :8083  db chat_db
├── ingestion-worker/      :8084  aynı document_db, HTTP kapalı
└── gateway/               :8087
```

Bağımlılık yönü:

- `common-web` → `common-security` → (oauth2 resource server) ve `common-core`
- user, document, chat, ingestion ve gateway `common-web` kullanır. WebFlux modülü yoktur.
- user, document, chat testleri `common-security` test jar'ını (`classifier=tests`) kullanır. İçinde `com.documind.platform.security.TestJwtSupport` vardır.

`docs/` gitignore'dadır. Bu `SYSTEM.md` ignore değildir.

## Değiştirilmemesi gereken kurallar

1. Her servlet servis JWT'yi kendisi doğrular. Downstream kimlik için `X-User-Id`, `X-User-Email`, `X-User-Roles` başlığına güvenilmez. Gateway bu başlıkları istemciden siler (`UserHeaderFilter`).
2. Principal `sub` claim'idir ve UUID'dir. Roller `realm_access.roles` içindedir. `KeycloakRoleConverter` `ROLE_` önekini ekler. `CurrentUser.roles` öneksiz tutulur.
3. Audience `documind-api`. Issuer `http://localhost:8180/realms/documind`. Property `spring.security.oauth2.resourceserver.jwt.issuer-uri` ve `audiences`. Ayrı `app.security.audience` yoktur. Özel `JwtDecoder` bean'i yazma. Boot decoder üretir.
4. `/internal/**` gateway rotalarında yoktur. Servlet servislerde `app.security.protect-internal` varsayılan `true` ve bu yol `ROLE_SERVICE` ister. Config `ResourceServerSecurityConfig`.
5. Hata gövdesi `ErrorResponse` ve `application/problem+json`. Başarı gövdesini kendiliğinden `ApiResponse` ile sarma. Controller'lar bugün ham DTO, `List`, `Page` veya boş gövde döner. `202` ve `204` zarflanmaz.
6. `GlobalExceptionHandler` `@ExceptionHandler` içinde interface kullanamaz. `BaseException` yakalanır. Servise özel exception'lar kendi `*ExceptionHandler` sınıflarındadır.
7. Kota işlemi `operationId` ile tektir. Aynı id ikinci kez bakiyeyi değiştirmez.
8. Hesap silme HTTP cevabında kullanıcıyı silmez. Outbox satırı yazar ve `202` döner.
9. Belge ve sohbet sorguları `owner_id = jwt.sub` filtresi olmadan yazılmaz.
10. Embedding boyutu 768'dir. pgvector operatörü `<=>`, indeks `hnsw` ve `vector_cosine_ops`.
11. `HttpStatus.PAYLOAD_TOO_LARGE` `CommonErrorCode` içinde durur ve deprecated'dir. İstenmedikçe değiştirme.
12. Keycloak realm JSON dosyalarını commit etme.

## platform-common

### common-core

Spring Security ve servlet yok. `spring-web` yok. Jackson annotations, validation, JPA API ve slf4j var. `ErrorCode.httpStatus()` `int` döner, `HttpStatus` döndürmez.

| Paket | Sınıf | Görevi |
| --- | --- | --- |
| `api` | `ApiResponse`, `PageResponse`, `PageMeta`, `ResponseMeta`, `ResponseStatus`, `ErrorResponse` | Başarı zarfı ve RFC 9457 hata |
| `exception` | `ErrorCode`, `CommonErrorCode`, `BaseException`, `BusinessException`, `ConflictException`, `NotFoundException`, `ExternalServiceException`, `ValidationErrors` | Hata modeli |
| `context` | `TraceContext`, `TraceHeaders` | MDC ve başlık adları |
| `persistence` | `CreatedAtEntity`, `AuditedEntity` | `created_at` / `updated_at` |
| `messaging` | `DocumentQueues`, `DocumentUploadedEvent`, `UserDeletedEvent` | Kuyruk sabitleri ve olay tipleri |
| `validation` | `ValidationMessages` | Bean Validation mesajları |

`ErrorResponse` alan sırası: `type`, `title`, `status`, `detail`, `instance`, `code`, `traceId`, `timestamp`, `errors`. `type` URI'si `urn:documind:error:{kebab-code}`. `traceId` yazılırken `TraceContext.currentTraceId()` çağrılır. Bu metot MDC anahtarı `correlationId` okur (`TraceContext.TRACE_ID_KEY = TraceHeaders.MDC_CORRELATION_KEY`). OpenTelemetry gelince bu anahtar `traceId` olmalı. Şimdi değiştirme, filtre hâlâ `correlationId` yazar.

`ApiResponse.ok` mesajı `"Success"` yapar. `page()` Spring'in 0 tabanlı sayfasına `PageMeta` içinde 1 ekler. user-service `spring.data.web.pageable.one-indexed-parameters=true` kullanır.

`NotFoundException` mesajı `resource + " not found: " + id` biçimindedir. `ConflictException` varsayılan kodu `CONFLICT`tır. `ExternalServiceException` `serviceName` tutar. Handler bu adı istemciye basmaz. `getMessage()` gider.

`ValidationErrors` alan kodları: `REQUIRED`, `INVALID_FORMAT`, `MIN`, `MAX`, `SIZE`, `UNKNOWN_FIELD`, değilse `INVALID`.

`CommonErrorCode` değerleri: `VALIDATION_ERROR` 400, `MALFORMED_REQUEST` 400, `PAYLOAD_TOO_LARGE` 413, `PRECONDITION_FAILED` 412, `MISSING_PARAMETER` 400, `UNAUTHORIZED` 401, `FORBIDDEN` 403, `NOT_FOUND` 404, `METHOD_NOT_ALLOWED` 405, `NOT_ACCEPTABLE` 406, `CONFLICT` 409, `CONCURRENT_MODIFICATION` 409, `UNSUPPORTED_MEDIA_TYPE` 415, `TOO_MANY_REQUESTS` 429, `INTERNAL_ERROR` 500, `BAD_GATEWAY` 502, `SERVICE_UNAVAILABLE` 503, `GATEWAY_TIMEOUT` 504.

Kalıcılık: `CreatedAtEntity` yalnızca `created_at` ve `@PrePersist`. `AuditedEntity` buna `updated_at` ve `@PreUpdate` ekler. Kullanım: `UserProfile`, `Document`, `Conversation` → `AuditedEntity`. `Message`, `QuotaOperation`, `OutboxEvent`, `DocumentChunk` → `CreatedAtEntity`.

### common-security

Servlet ve WebFlux yok.

- `com.documind.platform.security.ResourceServerProperties`. Prefix `app.security`. Tek alan `protectInternal`, varsayılan `true`.
- `com.documind.platform.security.keycloak.KeycloakRoleConverter`. `realm_access.roles` → `ROLE_*`. `realmRoles` package-private'dır ve `ROLE_` önekini soyup ham rol kümesi döner.
- `com.documind.platform.security.keycloak.CurrentUser`. Record `(UUID id, String email, Set<String> roles)`. `from(Jwt)`, `from(Authentication)`, `hasRole`.
- Test: `TestJwtSupport` RSA JWT üretir. Issuer `http://localhost:8180/realms/documind`, audience `documind-api`. `JwtDecoderSupportTest` yanlış audience ve yanlış issuer'ı reddeder.

### common-web

Auto-config import dosyası: `common-web/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.

- `ResourceServerSecurityConfig`. `@ConditionalOnWebApplication(SERVLET)` ve `app.security.resource-server.enabled` (yoksa açık). CSRF, httpBasic, formLogin kapalı. Session STATELESS. `permitAll`: `/actuator/health`, `/actuator/health/**`, `/actuator/prometheus`, `/error`, `OPTIONS /**`. `protectInternal` ise `/internal/**` → `hasRole("SERVICE")`. Kalan her şey authenticated. JWT converter `KeycloakRoleConverter`, principal `sub`. 401/403 `JsonAuthenticationEntryPoint` ve `JsonAccessDeniedHandler`. CORS bean'i varsa ve tipi `HandlerMappingIntrospector` değilse kullanılır.
- `GlobalExceptionHandler`. `BaseException`, validation, `DataIntegrityViolationException` → `CONFLICT`, optimistic/pessimistic lock → `CONCURRENT_MODIFICATION`, bozuk JSON, eksik parametre, multipart limit.
- `CommonWebAutoConfiguration`. Servlet auto-config kayıt noktası. İz filtresi yok. `traceId` alanı OpenTelemetry ve Micrometer Tracing eklenince MDC anahtarı `traceId` üzerinden dolacak.

## Gateway

Paket `com.documind.gateway`. Starter `spring-cloud-starter-gateway-server-webmvc`. Reactive starter ve `GatewaySecurityConfig` yoktur. Güvenlik `common-web` auto-config'idir. `GatewayJwtStartupCheck` issuer ve audience boşsa açılışı durdurur. Decoder bean'i gateway'de yazılmaz. Boot, `issuer-uri` ve `audiences` ile servlet `JwtDecoder` üretir.

Filtre sırası:

| Sınıf | Order | İş |
| --- | --- | --- |
| `CorrelationIdFilter` | `HIGHEST_PRECEDENCE` | `X-Correlation-Id`, MDC `correlationId` |
| `UserHeaderFilter` | `+10` | `x-user-id`, `x-user-email`, `x-internal-user`, `forwarded` silinir. `x-forwarded-for` ve `x-real-ip` bağlantı IP'si olur |
| `SecurityHeaderFilter` | `+20` | `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, `Permissions-Policy`, `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'` |
| `RequestLoggingFilter` | sonraki | istek logu |

`RouteConfig` üç `RouterFunction` kurar. Her biri `BeforeFilterFunctions.requestSize` (varsayılan 2MB), `HandlerFunctions.http()`, `BeforeFilterFunctions.uri`, `RateLimitFilters`, `ResilienceConfig.breaker`, sonra `CorsConfig.stripDownstreamCors`.

Rotalar ve limit (`application-local.properties`):

| id | path | hedef property | kapasite | pencere | anahtar | Redis hata |
| --- | --- | --- | --- | --- | --- | --- |
| users | `/api/users/**` | `app.gateway.user-uri` | 60 | 1m | `USER_OR_IP` | `OPEN` |
| documents | `/api/documents/**` | `app.gateway.document-uri` | 60 | 1m | `USER_OR_IP` | `OPEN` |
| chat | `/api/chat/**` | `app.gateway.chat-uri` | 30 | 1m | `USER_OR_IP` | `OPEN` |

`OPEN` Redis yokken isteği geçirir. `CLOSED` reddeder. Limit dolunca 429. Sınıflar `gateway/ratelimit/` altındadır: `RateLimiter`, `RateLimitFilters`, `KeyResolver`, `RedisClient`, `RateLimitConfig`.

CORS `gateway/src/main/resources/application.yml`. Origin varsayılanı `http://localhost:5199`. İzinli ve expose edilen başlık `X-Correlation-Id`. `allow-credentials: true`.

`server.forward-headers-strategy=none`. Log: `logging.pattern.level=%5p [${spring.application.name:},%X{correlationId:-}]`.

Güvenlik health, prometheus, `/error` ve `OPTIONS` dışında authenticated ister. `app.security.protect-internal` varsayılan `true` olduğu için `/internal/**` gateway'de de `SERVICE` rolü ister. Gateway bu yolu yayınlamaz. Issuer veya audience boşsa `GatewayJwtStartupCheck` açılışı `IllegalStateException` ile keser. Diğer servlet servislerde bu kontrol yoktur. Audience property'si unutulursa Boot audience kontrolünü atlar.

## user-service

Paket `com.documind.user`. Port 8081. Veritabanı `user_db`. `ddl-auto=validate`. Flyway açık.

### HTTP

| Metot | Yol | Yetki | Dönüş | Sınıf |
| --- | --- | --- | --- | --- |
| GET | `/api/users/me` | authenticated | `UserProfileResponse` | `UserController` |
| DELETE | `/api/users/me` | authenticated + taze login | boş, 202 | `UserController` |
| GET | `/api/users` | `ADMIN`, sayfa boyutu 20 | `Page<AdminProfileResponse>` | `UserController` |
| POST | `/internal/profiles/{id}/quota/consume` | `SERVICE` | `QuotaResponse` | `InternalQuotaController` |
| POST | `/internal/profiles/{id}/quota/release` | `SERVICE` | `QuotaResponse` | `InternalQuotaController` |

Kota gövdesi `QuotaAmountRequest(UUID operationId, @Min(1) int amount)`. Bu repodaki tek `@Valid` gövde budur.

### Profil

`ProfileServiceImpl.getOrCreate`:

1. `CurrentUser.from(jwt)`.
2. Bu id için `USER_DELETED` outbox varsa `AccountDeletionPendingException` → HTTP 409 `ACCOUNT_DELETION_PENDING`.
3. `insertIfAbsent(id, email, name, quotaLimit)`. Limit `app.account.default-quota-limit`, varsayılan 100.
4. E-posta ve ad token'dan güncellenir. Ad sırası `name`, yoksa `preferred_username`.

`UserProfile` tablo `user_profiles`. Id Keycloak `sub` ile aynıdır, veritabanı üretmez. Kolonlar: `email` unique, `full_name`, `quota_limit`, `quota_used`, `created_at`, `updated_at`. `quota_used >= 0`.

### Kota

`QuotaServiceImpl`. `quota_operations` tablosu `operationId` birincil anahtardır. `insertIfAbsent` 0 dönerse işlem daha önce yapılmıştır ve bakiye değişmez. Consume, `profiles.consumeQuota` 0 dönerse profil yoksa 404, varsa `QuotaExceededException` → 429 `QUOTA_EXCEEDED`. Release, kullanılan miktarın altına inemez. `IllegalStateException` fırlatır. Bu exception yerel handler'da değildir, 500 olur.

### Hesap silme

`AccountDeletionServiceImpl.request`:

- Taze an: `auth_time` ve `iat` içinden daha yenisi. `app.account.reauth-max-age` varsayılan `5m`. Eskiyse `ReauthenticationRequiredException` → 403 `REAUTHENTICATION_REQUIRED`.
- Outbox'a `OutboxEvent.pending("User", id, USER_DELETED, json)` yazılır. JSON `UserDeletedEvent`. Aynı aggregate için ikinci insert `DataIntegrityViolationException` yutar. Cevap yine 202'dir.

`OutboxEvent` tablo `outbox_events`. Durumlar `PENDING`, `PROCESSING`, `FAILED`, `PROCESSED`, `DEAD`. Tek tip `USER_DELETED`. Payload JSON. `attempts`, `available_at`, `processed_at`, `last_error`.

`OutboxRelay` `@Scheduled(fixedDelayString = "${app.outbox.poll-interval:2s}")`. Batch `app.outbox.batch-size` varsayılan 20. Transaction içinde due satırları `PROCESSING` yapar, sonra handler çalışır, başarıda `PROCESSED`. Hata `markFailed`. Bekleme `min(300, 2^attempts)` saniye. `app.outbox.max-attempts` varsayılan 10, sonra `DEAD`.

`OutboxReconciler` `app.outbox.reconcile-interval` 30s. `PROCESSING` ve `app.outbox.stuck-after` 10 dakikadan eski satırı `PENDING` yapar.

`UserDeletedHandler` → `DeletionSteps.execute` sırası sabittir:

1. `KeycloakAdminClient.disableUser`
2. `logoutUser`
3. `DELETE {documentBaseUrl}/internal/owners/{ownerId}`
4. `DELETE {chatBaseUrl}/internal/owners/{ownerId}`
5. `user_profiles` satırını sil
6. `KeycloakAdminClient.deleteUser`

Purge `404` ise o serviste kayıt yok sayılır. Başka hata `DownstreamPurgeException` olur ve outbox tekrar dener. Token `ServiceTokenProvider` (`keycloakInternalTokenProvider`) client-credentials access token'ıdır. Header `Authorization: Bearer`.

`KeycloakProperties` prefix `app.keycloak`. Alanlar `admin-base-url`, `token-uri`, `realm`, `admin.client-id`, `admin.client-secret`, `internal.client-id`, `internal.client-secret`. Yerel değerler `application-local.yml` içindedir.

`DownstreamProperties` prefix `app.clients`: `document-base-url`, `chat-base-url`.

`UserExceptionHandler` yalnızca üç exception'ı `ErrorResponse`'a çevirir: pending, reauth, quota. `KeycloakAdminException` ve `DownstreamPurgeException` bu handler'da yoktur.

Flyway: `V1__user_profiles.sql`, `V2__outbox.sql`, `V3__quota_operations_and_outbox_indexes.sql`.

## document-service

Paket `com.documind.document`. Port 8082. Veritabanı `document_db`. Flyway açık. `ddl-auto` yerel dosyada ayrıca yazılmaz. JPA entity'ler Flyway şemasıyla uyumludur.

### HTTP

| Metot | Yol | Yetki | Dönüş |
| --- | --- | --- | --- |
| GET | `/api/documents` | authenticated | `List<DocumentController.DocumentResponse>` sahip filtresi, `createdAt` desc |
| GET | `/api/documents/{id}` | authenticated | aynı DTO. Sahip değilse `NotFoundException("document", id)` |
| DELETE | `/internal/owners/{ownerId}` | `SERVICE` | 204. `documents.deleteByOwnerId`. Chunk'lar FK `ON DELETE CASCADE` |

Liste DTO alanları: `id`, `fileName` (`originalFilename`), `contentType`, `sizeBytes`, `status`. Başka bir `DocumentResponse` `document/dto/response` paketindedir. İkisi karıştırılmamalı. Interface `document/service/DocumentService.java` ikinci DTO'yu kullanır ve `upload`, `list`, `get`, `delete` tanımlar. Bu interface'i implement eden sınıf yoktur. Controller repository'yi doğrudan kullanır.

### Belge modeli

Tablo `documents`. `V1__documents.sql`.

- `id` UUID, DB üretir.
- `owner_id` zorunlu, güncellenmez.
- `title`, `original_filename` 255.
- `content_type` yalnızca `application/pdf`, `text/plain`, `text/markdown`.
- `size_bytes > 0`.
- `checksum_sha256` CHAR(64). Unique `(owner_id, checksum_sha256)`.
- `storage_path` 500. MinIO nesne anahtarı.
- `status` `PENDING | PARSING | EMBEDDING | READY | FAILED`.
- `page_count`, `chunk_count` default 0, `embedding_model`, `error_message`, `indexed_at`, `created_at`, `updated_at`.

`Document.pending(...)` durumu `PENDING` ve `chunkCount` 0 yapar. `markFailed`, `changeStatus` vardır. Upload servisi olmadığı için bu fabrika bugün HTTP'den çağrılmaz.

`DocumentUploadPolicy` (`app.documents.max-file-size` varsayılan 2MB, servlet multipart da 2MB):

- İzinli türler PDF, text/plain, text/markdown.
- Uzantı eşlemesi: `pdf`, `txt`, `md`, `markdown`.
- `checksum(MultipartFile)` SHA-256 hex.
- İhlaller: `InvalidDocumentFileException`, `UnsupportedFileTypeException` (`UNSUPPORTED_FILE_TYPE`, 415), `FileTooLargeException` (`FILE_TOO_LARGE`, `CONTENT_TOO_LARGE`). `DocumentExceptionHandler` bunları `ErrorResponse` yapar.

`MinioObjectStorage` `IObjectStorage` implementasyonudur. Config `MinioConfig`. Compose servisi `minio`, port 9000, kullanıcı `MINIO_ACCESS_KEY` / `MINIO_SECRET_KEY`.

`DocumentEventPublisher.publishUploaded(documentId, ownerId)` kuyruğa JSON basar. Onu çağıran bir servis yoktur. Kuyruk durable olarak `DocumentEventConfig` içinde deklare edilir.

### Parça ve arama

Tablo `document_chunks`. `V2__document_chunks.sql`. `CREATE EXTENSION vector`. Embedding `VECTOR(768)`. HNSW indeks `vector_cosine_ops`. Unique `(document_id, chunk_index)`. `content` boş olamaz. `metadata` jsonb default `{}`.

`DocumentChunk.create` embedding yazmaz. `assignEmbedding(float[])` yazar. Repository:

- `deleteByDocumentId`, `clearEmbeddings`
- `findPendingEmbedding`, `countPendingEmbedding` (`embedding is null`)
- `searchByUser(ownerId, float[] queryVector, limit)`
- `searchInDocuments(ownerId, documentIds, queryVector, limit)`

Native SQL yalnızca `d.owner_id = :ownerId`, `d.status = 'READY'` ve `c.embedding IS NOT NULL` satırlara bakar. Sıra `c.embedding <=> CAST(:queryVector AS vector)`. Skor `1 - uzaklık`. Vektör literal `[f1,f2,...]` olur. Bu metotları çağıran bir application service yoktur.

## chat-service

Paket `com.documind.chat`. Port 8083. Veritabanı `chat_db`. Flyway açık. Testte H2, `MODE=PostgreSQL`, Flyway kapalı.

| Metot | Yol | Dönüş |
| --- | --- | --- |
| GET | `/api/chat/conversations` | Sahibin konuşmaları, `updatedAt` desc. `ConversationResponse(id, title)` |
| GET | `/api/chat/conversations/{id}` | Sahip değilse `NotFoundException("conversation", id)` |
| GET | `/api/chat/conversations/{id}/messages` | `MessageResponse(id, role, content, citations)`, `createdAt` artan |
| DELETE | `/internal/owners/{ownerId}` | 204. Sahibin konuşmalarını siler. Mesajlar FK cascade |

`conversations`: `id`, `owner_id`, `title` 200, `created_at`. `V2__conversations_updated_at.sql` `updated_at` ekler çünkü entity `AuditedEntity`.

`messages`: `conversation_id`, `role` 10, `content` text, `citations` jsonb, `created_at`. `Message.create(conversationId, role, content, citations)` vardır. POST ucu yoktur.

LLM istemcisi, embedding istemcisi ve chat'ten document-service'e arama çağrısı yoktur.

## ingestion-worker

Paket `com.documind.ingestion`. Port 8084. Aynı `document_db`. `spring.flyway.enabled=false`. Şemayı document-service yönetir.

`app.security.resource-server.enabled=false`. Böylece `common-web` içindeki `ResourceServerSecurityConfig` yüklenmez. `WorkerSecurityConfig` health'i açar, diğer her HTTP isteğini `denyAll` yapar.

`DocumentUploadedListener` durable kuyruk `DocumentQueues.DOCUMENT_UPLOADED` dinler. Metot `onUploaded(String body)` gövdeyi `Received document.uploaded {}` diye loglar. Parse, parçalama, embedding ve durum geçişi yoktur.

## Kimlik ve Keycloak

Compose: `quay.io/keycloak/keycloak:26.0`, `start-dev --import-realm`, host port 8180, container 8080. Realm dosyası `keycloak/realm-documind.json`. Ayrı Postgres `keycloak-db`. Admin `KC_BOOTSTRAP_ADMIN_*`.

Servisler issuer'ı tarayıcının gördüğü adresten doğrular: `KEYCLOAK_ISSUER=http://localhost:8180/realms/documind`. JWK set container ağında `http://keycloak:8080/realms/documind/protocol/openid-connect/certs` olabilir. İkisi farklı host'tur. Issuer claim'i localhost olarak kalır.

`TestJwtSupport.token(...)` testlerde Keycloak'suz RSA token üretir. user ve document controller testleri yanlış audience'ın 401 olduğunu doğrular.

## Hata yolu

Servlet isteği:

1. Yetkisiz istek `JsonAuthenticationEntryPoint`. Yasak istek `JsonAccessDeniedHandler`.
2. Controller exception'ı `@RestControllerAdvice`. user ve document yerel handler'ları kendi tiplerini alır. Diğerleri `GlobalExceptionHandler`.
3. `DataIntegrityViolationException` 409 `CONFLICT`. Optimistic lock 409 `CONCURRENT_MODIFICATION`.
4. `ErrorResponse.of` trace'i o andaki MDC'den okur. Servlet servislerde bu anahtarı yazan bir filtre yoktur. Gateway `CorrelationIdFilter` yalnızca kendi logunda `correlationId` tutar. OpenTelemetry eklenince MDC anahtarı `traceId` olur.

Gateway hataları servlet zinciri ve MVC gateway cevabıdır.

## Altyapı

`docker-compose.yml`:

| Servis | İmaj | Host portu |
| --- | --- | --- |
| postgres | `pgvector/pgvector:pg16` | `${POSTGRES_PORT}` → 5432. Üç DB init script `docker/postgres/init-databases.sql` |
| redis | `redis:7-alpine` | `${REDIS_PORT:-6379}` |
| rabbitmq | `rabbitmq:3-management-alpine` | `${RABBITMQ_PORT}` → 5672, management `${RABBITMQ_MANAGEMENT_PORT}` → 15672 |
| minio | `cgr.dev/chainguard/minio` | `${MINIO_PORT:-9000}` |
| keycloak | 26.0 | 8180 → 8080 |
| user-service | Dockerfile `MODULE=user-service` | 8081 |
| document-service | aynı | host portu yok |
| chat-service | aynı | host portu yok |
| ingestion-worker | aynı | host portu yok |
| gateway | aynı | `${PORT:-8087}` |

Yerel profil `local`. Config `optional:file:.env[.properties]`. Örnek env `.env.example`.

Çalıştırma:

```
docker compose up -d --build
.\mvnw.cmd -pl user-service spring-boot:run
.\mvnw.cmd verify
```

CI `.github/workflows/backend.yml`. Java 21 Temurin. `./mvnw -B verify`. Env `LLM_PROVIDER=mock`. Test raporu ve Jacoco artifact olur.

Test türleri:

- `*Test`: JUnit 5, AssertJ, Mockito. `mvn test`.
- Controller testleri MockMvc ve `TestJwtSupport`. Document Testcontainers `pgvector/pgvector:pg16`. Chat controller H2.
- `*IT` yalnızca user-service: `KeycloakResourceServerIT`, `OutboxRelayIT`. Failsafe, `mvn verify`. WireMock user IT içindedir.
- Gateway ve ingestion-worker'da test sınıfı yoktur.

Windows PowerShell'de `-Dtest=A,B` tırnaksız yazılırsa virgül parametre böler. Şöyle ver: `"-Dtest=JwtDecoderSupportTest,KeycloakRoleConverterTest,CurrentUserTest"`.

## Bir agent işe başlarken

1. İstenen davranış durum tablosunda "yok" veya "imza var" ise yeni sınıf yaz. Var olan controller'ı sessizce `ApiResponse` ile sarma.
2. Belge yükleme eklenecekse `DocumentService` implementasyonu, sahip olarak `jwt.sub`, politika `DocumentUploadPolicy`, dosya MinIO, satır `Document.pending`, ardından `DocumentEventPublisher`. Aynı checksum aynı sahipte unique constraint'tir. Bunu 409 `CONFLICT` olarak bırak. `GlobalExceptionHandler` zaten `DataIntegrityViolationException` yakalar.
3. Ingestion gerçek iş yapacaksa listener JSON'u `documentId` ve `ownerId` olarak okumalı, belgeyi `PARSING` → parça → `EMBEDDING` → `READY` geçirmeli, hata `markFailed`. Embedding `float[768]`. Worker HTTP açmamalı.
4. Sohbet sorusu eklenecekse arama `DocumentChunkRepository` sahibi filtresini atlamamalı. Kota `operationId` ile user-service `/internal` ucuna gitmeli. Gateway bu yolu yayınlamaz. Çağrı servis token'ı taşır.
5. Gateway MVC kalır. WebFlux güvenlik zinciri ekleme. `common-webflux` silindi.
6. `com.documind.platform.messaging` tipleri yoksa document ve user derlemesi bu importlarda kırılır. Önce o üç sınıfı `common-core`'a geri koy.

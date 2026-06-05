# BadmintonHub Backend

Backend system for managing badminton court bookings with Clean Architecture, PostgreSQL, Redis, Kafka, and JWT security.

## Modules

- `badmintonhub-domain`: domain model and business rules
- `badmintonhub-application`: use cases and ports
- `badmintonhub-adapter-in-web`: REST API adapter
- `badmintonhub-adapter-out-persistence`: PostgreSQL/JPA adapter
- `badmintonhub-adapter-out-redis`: Redis adapter
- `badmintonhub-adapter-out-kafka`: Kafka adapter
- `badmintonhub-adapter-security`: JWT and password security adapter
- `badmintonhub-bootstrap`: Spring Boot application bootstrap

## Run Locally

Start infrastructure:

```bash
docker compose up -d
```

Run the app from IntelliJ with `com.badmintonhub.BadmintonHubApplication`, or from the terminal:

```bash
./mvnw.cmd clean package -DskipTests
java -jar .\badmintonhub-bootstrap\target\badmintonhub-bootstrap-0.0.1-SNAPSHOT.jar
```

For local demo data and Swagger access, run with the `dev` profile:

```bash
./mvnw.cmd clean package -DskipTests
java -jar .\badmintonhub-bootstrap\target\badmintonhub-bootstrap-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

Health check:

```bash
curl http://localhost:8080/api/v1/health
```

Swagger UI is available only in the `dev` profile:

- `http://localhost:8080/swagger-ui.html`
- `http://localhost:8080/v3/api-docs`

## Seed Users

The `dev` profile seeds demo users, courts, service items, and promotions when `badmintonhub.seed.enabled=true`:

- `admin` / `admin123` with role `ADMIN`
- `manager` / `admin123` with role `MANAGER`
- `cashier` / `admin123` with role `CASHIER`

Without the `dev` profile, insert an admin manually. The example password is `admin123`.

```sql
INSERT INTO employees (id, full_name, username, password_hash, role, status)
VALUES (
  '11111111-1111-1111-1111-111111111111',
  'System Admin',
  'admin',
  '$2a$10$dDbEUaWK0E4E7xeTNuOKueql9Kuj4WpdV1smbE3r78w/ioDqjGKEG',
  'ADMIN',
  'ACTIVE'
);
```

## Login

```bash
curl -X POST http://localhost:8080/api/v1/auth/login ^
  -H "Content-Type: application/json" ^
  -d "{\"username\":\"admin\",\"password\":\"admin123\"}"
```

The response includes `accessToken`, `tokenType`, `expiresIn`, `employeeId`, `username`, and `role`.

## Create Booking

`POST /api/v1/bookings` requires a bearer token with role `ADMIN`, `MANAGER`, or `CASHIER`.

```bash
curl -X POST http://localhost:8080/api/v1/bookings ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer %ACCESS_TOKEN%" ^
  -d "{\"employeeId\":\"11111111-1111-1111-1111-111111111111\",\"courtId\":\"22222222-2222-2222-2222-222222222222\",\"startTime\":\"2026-06-05T18:00:00\",\"endTime\":\"2026-06-05T20:00:00\",\"depositAmount\":0}"
```

Unauthenticated booking requests return `401`.

Critical write endpoints support `Idempotency-Key`. Reusing the same key and identical request replays the stored response; reusing a key with a different body returns `409 IDEMPOTENCY_CONFLICT`.

```bash
curl -X POST http://localhost:8080/api/v1/bookings ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer %ACCESS_TOKEN%" ^
  -H "Idempotency-Key: create-booking-001" ^
  -d "{\"employeeId\":\"11111111-1111-1111-1111-111111111111\",\"courtId\":\"22222222-2222-2222-2222-222222222222\",\"startTime\":\"2026-06-05T18:00:00\",\"endTime\":\"2026-06-05T20:00:00\",\"depositAmount\":0}"
```

## Frontend Read Endpoints

Roles: `ADMIN`, `MANAGER`, `CASHIER`.

- `GET /api/v1/courts`
- `GET /api/v1/service-items`
- `GET /api/v1/promotions/available`
- `GET /api/v1/bookings/{bookingId}`
- `GET /api/v1/schedules?date=2026-06-05`

Example:

```bash
curl "http://localhost:8080/api/v1/schedules?date=2026-06-05" ^
  -H "Authorization: Bearer %ACCESS_TOKEN%"
```

## Admin CRUD

Admin endpoints require JWT. Courts, service items, and promotions allow `ADMIN` and `MANAGER`; employee management is `ADMIN` only.

```bash
curl -X POST http://localhost:8080/api/v1/admin/courts ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer %ACCESS_TOKEN%" ^
  -d "{\"code\":\"A09\",\"basePricePerHour\":100000,\"locationNote\":\"Demo court\",\"status\":\"AVAILABLE\"}"

curl -X PATCH http://localhost:8080/api/v1/admin/service-items/%SERVICE_ITEM_ID%/stock ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer %ACCESS_TOKEN%" ^
  -d "{\"adjustment\":10,\"reason\":\"restock\"}"

curl -X POST http://localhost:8080/api/v1/admin/promotions ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer %ACCESS_TOKEN%" ^
  -d "{\"code\":\"DEMO20\",\"discountType\":\"PERCENTAGE\",\"discountValue\":20,\"remainingQuantity\":10,\"expiredAt\":\"2026-07-01T00:00:00\",\"status\":\"ACTIVE\"}"

curl -X POST http://localhost:8080/api/v1/admin/employees ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer %ACCESS_TOKEN%" ^
  -d "{\"fullName\":\"New Cashier\",\"username\":\"newcashier\",\"password\":\"secret123\",\"role\":\"CASHIER\",\"status\":\"ACTIVE\"}"
```

No hard-delete endpoint is provided. Use status updates instead.

## Promotion, Cancellation, And Reports

Apply a promotion to an active booking. Roles: `ADMIN`, `MANAGER`, `CASHIER`.

```bash
curl -X POST http://localhost:8080/api/v1/bookings/%BOOKING_ID%/promotion ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer %ACCESS_TOKEN%" ^
  -d "{\"promotionCode\":\"SAVE50\"}"
```

Cancel a booking and optionally record a refund. Roles: `ADMIN`, `MANAGER`, `CASHIER`.

```bash
curl -X POST http://localhost:8080/api/v1/bookings/%BOOKING_ID%/cancel ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer %ACCESS_TOKEN%" ^
  -d "{\"reason\":\"customer requested\",\"refundAmount\":50000,\"refundPaymentMethod\":\"CASH\",\"transactionCode\":\"RF-001\"}"
```

Daily revenue report. Roles: `ADMIN`, `MANAGER`; `CASHIER` receives `403`.

```bash
curl "http://localhost:8080/api/v1/reports/daily-revenue?date=2026-06-05" ^
  -H "Authorization: Bearer %ACCESS_TOKEN%"
```

Manual lifecycle verification:

1. Start PostgreSQL, Redis, Kafka with `docker compose up -d`.
2. Login as `admin`.
3. Seed an active promotion with `remaining_quantity > 0`.
4. Create a booking with deposit.
5. Apply the promotion and confirm `promotions.remaining_quantity` decreases.
6. Cancel the booking with a refund and confirm the booking is `CANCELLED`.
7. Confirm the refund payment row exists.
8. Create another booking for the same court/time to confirm cancelled bookings no longer block overlap.
9. Create and complete another booking, including service items and final payment.
10. Call the daily revenue report and inspect totals.
11. Confirm outbox rows become `PUBLISHED` and audit rows exist.

## Kafka Outbox

Booking creation writes an outbox row in the same transaction. It does not publish directly to Kafka.

The scheduled relay reads `PENDING` and retryable `FAILED` rows from `outbox_events`, publishes each event to `badmintonhub.booking.events` using the aggregate id as the key, then marks the row `PUBLISHED`. Publish failures mark the row `FAILED` for retry; rows are not deleted.

Configuration lives in `badmintonhub-bootstrap/src/main/resources/application.yml`:

```yaml
badmintonhub:
  kafka:
    booking-events-topic: badmintonhub.booking.events
  outbox:
    relay:
      enabled: true
      fixed-delay: 5000
      batch-size: 25
```

Manual verification:

```bash
docker compose up -d
./mvnw.cmd -pl badmintonhub-bootstrap -am spring-boot:run
curl http://localhost:8080/api/v1/health
# login, create booking with Bearer token, then inspect outbox_events for PUBLISHED
```

Kafka topic:

```bash
docker exec -it badmintonhub-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
```

## Verification

Live E2E smoke checklist:

1. `docker compose up -d`
2. Start the packaged jar with `--spring.profiles.active=dev`.
3. Verify health, Swagger, login, unauthenticated booking `401`, read endpoints, booking idempotency, promotion idempotency, check-in, service-item idempotency, check-out idempotency, daily report role rules, schedule, outbox, audit, and `X-Request-Id`.

```bash
./mvnw.cmd -pl badmintonhub-application,badmintonhub-adapter-in-web,badmintonhub-adapter-out-persistence,badmintonhub-adapter-out-redis,badmintonhub-adapter-out-kafka,badmintonhub-adapter-security,badmintonhub-bootstrap -am test
./mvnw.cmd -pl badmintonhub-adapter-out-persistence -am -Dtest=BookingSchemaPostgresIT "-Dsurefire.failIfNoSpecifiedTests=false" test
./mvnw.cmd clean package -DskipTests
```

Each HTTP response includes `X-Request-Id`; logs include the same request id for correlation.

Known limitations:

- Courts, service items, promotions, and employees are not hard-deleted.
- Admin stock changes are adjustment-based and audited, but do not yet expose full audit history through an API.
- Swagger is intended for `dev`; production access remains JWT-protected unless explicitly opened by profile configuration.

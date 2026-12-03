# BadmintonHub Backend

BadmintonHub is a Spring Boot backend for badminton loaisan lichdat, thanhtoan, khuyenmai, service-item, report, audit, and outbox workflows. It is built as a Clean Architecture modular monolith for a university/course demo, with production-style deployment and operational basics.

## Tech Stack

- Java 25, Spring Boot 4, Maven multi-module
- PostgreSQL with Flyway migrations
- Redis for short-lived lichdat slot locks
- Kafka with transactional outbox relay
- JWT resource server security and BCrypt password hashing
- OpenAPI/Swagger for dev profile
- Docker Compose for local demo infrastructure

## Modules

- `badmintonhub-domain`: domain model, value objects, business exceptions
- `badmintonhub-application`: use cases, commands, results, ports
- `badmintonhub-adapter-in-web`: REST controllers and API DTOs
- `badmintonhub-adapter-out-persistence`: JPA, PostgreSQL, Flyway, repository adapters
- `badmintonhub-adapter-out-redis`: Redis slot lock adapter
- `badmintonhub-adapter-out-kafka`: Kafka outbox publisher
- `badmintonhub-adapter-security`: JWT and BCrypt adapters
- `badmintonhub-bootstrap`: Spring Boot app and dependency wiring

## Run Locally With IntelliJ

Start dependencies:

```bash
docker compose up -d
```

Run `com.badmintonhub.BadmintonHubApplication` from `badmintonhub-bootstrap` with the `dev` profile.

Useful URLs:

- Health: `http://localhost:8080/api/v1/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Run With Docker

Copy `.env.example` to `.env` if you want to override defaults. Do not commit real secrets.

Start infrastructure only:

```bash
docker compose up -d
```

Start infrastructure and app container:

```bash
docker compose --profile app up -d --build
```

The app container defaults to `SPRING_PROFILES_ACTIVE=docker,dev`, so it uses Docker service names and seeds demo data. Override `JWT_SECRET` for anything beyond a local demo.

## Render + Neon Deployment

Recommended free-tier course/demo setup:

- Backend: Render Web Service using the included `Dockerfile` or `render.yaml`
- Database: Neon PostgreSQL
- Message broker: Aiven Kafka (free tier)
- Cache/lock: Upstash Redis (free tier)
- Frontend: Vercel
- Backend profile: `prod,prod-managed` (or `prod-free` for PostgreSQL-only)

### Profile `prod,prod-managed` (Neon + Aiven + Upstash)

Render environment variables:

| Variable | Example | Notes |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod,prod-managed` | Enables managed Kafka/Redis settings. |
| `PORT` | Render-provided | App binds to `${PORT:8080}`. |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://host/db?sslmode=require` | Neon JDBC URL with SSL. |
| `SPRING_DATASOURCE_USERNAME` | `<neon-user>` | From Neon. |
| `SPRING_DATASOURCE_PASSWORD` | `<neon-password>` | From Neon. |
| `JWT_SECRET` | long random secret | Required in production. |
| `JWT_EXPIRATION` | `PT24H` | Access token lifetime (ISO-8601). Use `PT15M` once the frontend calls `/auth/refresh`. |
| `REFRESH_TOKEN_EXPIRATION` | `P7D` | Refresh token lifetime; renewed on every refresh. |
| `APP_CORS_ALLOWED_ORIGINS` | `https://your-app.vercel.app` | Comma-separated frontend origins. |
| `SPRING_DATA_REDIS_URL` | `rediss://default:token@host.upstash.io:6379` | **Recommended.** Copy from Upstash console. |
| `UPSTASH_REDIS_HOST` | `host.upstash.io` | Alternative to URL if you split credentials. |
| `UPSTASH_REDIS_PASSWORD` | `<token>` | Upstash password/token. |
| `REDIS_SSL_ENABLED` | `true` | Required for Upstash free tier. |
| `AIVEN_KAFKA_AUTH_METHOD` | `mtls` | Default on Aiven UI ("Client certificate"). Use `sasl` only if you switch auth in Aiven. |
| `AIVEN_KAFKA_BOOTSTRAP_SERVERS` | `kafka-xx.aivencloud.com:24339` | Host + Port from Aiven (not the full Service URI). |
| `AIVEN_KAFKA_ACCESS_CERT` | PEM | Show/download **Access certificate** from Aiven. |
| `AIVEN_KAFKA_ACCESS_KEY` | PEM | Show/download **Access key** (private key) from Aiven. |
| `AIVEN_KAFKA_CA_CERT` | PEM | Show/download **CA certificate** from Aiven. |
| `AIVEN_KAFKA_USERNAME` | `avnadmin` | Only when `AIVEN_KAFKA_AUTH_METHOD=sasl`. |
| `AIVEN_KAFKA_PASSWORD` | `<password>` | Only when using SASL in Aiven UI. |
| `KAFKA_LICHDAT_EVENTS_TOPIC` | `badmintonhub.lichdat.events` | Create this topic in Aiven first. |
| `DEMO_SEED_ENABLED` | `false` | Set `true` once for demo seed. |
| `SPRINGDOC_ENABLED` | `false` | Swagger disabled in prod. |

Upstash setup:

1. Open your Upstash Redis database in the console.
2. Copy the **Redis URL** (`rediss://...`) into `SPRING_DATA_REDIS_URL` on Render.
3. Free tier uses TLS (`rediss://`); no extra config needed when using the URL.

Aiven Kafka setup (Client certificate — no password):

1. In Aiven → Connect → keep **Client certificate** selected (not SASL).
2. **Topics → Add topic** (required — Aiven does not auto-create topics):
   - Name: `badmintonhub.lichdat.events`
   - Partitions: `1`
   - Replication: `2` (or match your plan; set `KAFKA_LICHDAT_EVENTS_REPLICAS` accordingly)
   - Without this step you will see: `UnknownTopicOrPartitionException` / `Topic ... not present in metadata`.
3. Set `AIVEN_KAFKA_BOOTSTRAP_SERVERS` = `<Host>:<Port>` (e.g. `kafka-xxx.h.aivencloud.com:24339`).
4. Click **Show** on Access certificate, Access key, CA certificate — paste each into Render env vars.
   Use `\n` for line breaks on Render (the app converts them automatically).
5. Deploy; outbox relay publishes lichdat events every 10 seconds.

If you prefer username/password: switch Aiven to **SASL**, set `AIVEN_KAFKA_AUTH_METHOD=sasl`, then use `AIVEN_KAFKA_USERNAME` + `AIVEN_KAFKA_PASSWORD`.

Neon setup:

1. Create a Neon project and database.
2. Copy the JDBC connection string with `?sslmode=require`.
3. Put datasource URL, username, and password into Render environment variables.
4. Let Flyway run on first deploy.

### Profile `prod-free` (PostgreSQL only)

Use when you do not want managed Kafka/Redis:

| Variable | Value |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod-free` |
| `KAFKA_ENABLED` | `false` |
| `REDIS_ENABLED` | `false` |
| `OUTBOX_RELAY_ENABLED` | `false` |

LichDat overlap safety still relies on PostgreSQL constraints. Outbox rows persist but are not relayed.

Render free limitations:

- Service may sleep when idle, so first request can be slow.
- Local filesystem is ephemeral.
- Managed free tiers have connection and throughput limits; outbox relay uses small batches (10 events / 10s).
- Suitable for course/demo deployment, not production operations.

## Login Brute-Force Protection

`POST /api/v1/auth/login` counts failed logins per username and per client IP in a fixed window
(Redis keys `auth:login:failures:*`; an in-memory store is used when Redis is disabled).

- A username is locked after 5 failures, a client IP after 20, each for 15 minutes from its first failure.
- While locked the endpoint answers `429 TOO_MANY_REQUESTS` with a `Retry-After` header, even for the right password.
- A successful login clears that username's failures. Unknown users, inactive users and wrong passwords get the same `401`.
- In `prod` / `prod-free` the client IP comes from `X-Forwarded-For` via `server.forward-headers-strategy=native`, which
  trusts only internal proxy hops; elsewhere the header is ignored, so it cannot be forged to dodge the IP limit.

| Variable | Default |
| --- | --- |
| `LOGIN_MAX_FAILURES_PER_USERNAME` | `5` |
| `LOGIN_MAX_FAILURES_PER_IP` | `20` |
| `LOGIN_THROTTLE_WINDOW` | `PT15M` |

To unlock during a demo: `redis-cli --scan --pattern 'auth:login:failures:*' | xargs redis-cli del`.

## Environment Variables

Local (`dev` / `docker`):

- `SPRING_DATASOURCE_*`, `SPRING_DATA_REDIS_HOST`, `SPRING_KAFKA_BOOTSTRAP_SERVERS`, `JWT_*`

Managed (`prod,prod-managed` on Render):

- `SPRING_DATA_REDIS_URL` (Upstash `rediss://` URL — recommended)
- `AIVEN_KAFKA_BOOTSTRAP_SERVERS`, `AIVEN_KAFKA_USERNAME`, `AIVEN_KAFKA_PASSWORD`, `AIVEN_KAFKA_CA_CERT`
- `KAFKA_LICHDAT_EVENTS_TOPIC` (default: `badmintonhub.lichdat.events`)

Feature flags (local / `prod-free` only):

- `REDIS_ENABLED`, `KAFKA_ENABLED`, `OUTBOX_RELAY_ENABLED`

See `.env.example` for demo values.

## Seed Users

The `dev` profile seeds:

- `admin` / `admin123` with role `ADMIN`
- `manager` / `admin123` with role `QUAN_LY`
- `cashier` / `admin123` with role `THU_NGAN`

It also seeds loaisans, service items, and khuyenmais, including active khuyenmai code `DEV10`.

Seed resources used by the HTTP demo:

- LoaiSans: `COURT-01` through `COURT-10`, including one `BAO_TRI_LUOI` and one `INACTIVE` demo loaisan
- Service items: water, sports drink, racket rental, shuttlecock tube, string repair
- KhuyenMais: `DEV10` active, `EXPIRED10` expired, `INACTIVE10` inactive

## API Demo

Use the IntelliJ HTTP Client collection:

`http/badmintonhub-demo.http`

It covers login, read endpoints, lichdat creation with idempotency replay, khuyenmai, check-in, service item, checkout, cancellation, daily report, schedule, and admin CRUD examples.

Frontend requests should pass JWT and idempotency headers like this:

```http
Authorization: Bearer <token>
Idempotency-Key: <unique-key-for-this-write-request>
```

Configured local frontend origins:

- `http://localhost:4200`
- `http://localhost:5173`
- `http://localhost:3000`

Security and validation errors use the same `ApiResponse` shape as successful controller responses:

```json
{
  "success": false,
  "code": "VALIDATION_ERROR",
  "message": "field: readable message",
  "data": null,
  "timestamp": "2026-06-06T00:00:00Z"
}
```

## Key Endpoints

- `POST /api/v1/auth/login`
- `GET /api/v1/loaisans`
- `GET /api/v1/service-items`
- `GET /api/v1/khuyenmais/available`
- `POST /api/v1/lichdats`
- `POST /api/v1/lichdats/{lichdatId}/khuyenmai`
- `POST /api/v1/lichdats/{lichdatId}/check-in`
- `POST /api/v1/lichdats/{lichdatId}/service-items`
- `POST /api/v1/lichdats/{lichdatId}/check-out`
- `POST /api/v1/lichdats/{lichdatId}/cancel`
- `GET /api/v1/reports/daily-revenue?date=YYYY-MM-DD`
- `GET /api/v1/schedules?date=YYYY-MM-DD`
- `GET /api/v1/admin/loaisans`
- `GET /api/v1/admin/service-items`
- `GET /api/v1/admin/khuyenmais`
- `GET /api/v1/admin/nhanviens`

## Documentation

- `docs/architecture.md`
- `docs/business-flow.md`
- `docs/race-condition-handling.md`
- `docs/event-driven-outbox.md`
- `docs/security.md`
- `docs/demo-script.md`
- `docs/technical-highlights.md`

## Manual Smoke Checklist

1. Start PostgreSQL, Redis, Kafka.
2. Start app with `dev` or `docker,dev` profile.
3. Health endpoint returns 200.
4. Swagger opens.
5. Login returns JWT.
6. Create lichdat works.
7. Replaying the same `Idempotency-Key` does not duplicate lichdat.
8. Apply khuyenmai decreases quantity once.
9. Check-in changes status to `DANG_CHOI`.
10. Add service item decreases stock once.
11. Check-out creates final thanhtoan.
12. Daily report shows revenue.
13. Kafka outbox rows become `PUBLISHED`.
14. Audit rows exist.
15. Cashier cannot access admin nhanvien or report endpoints.

## Build

```bash
.\mvnw.cmd clean package -DskipTests
```

CI is defined in `.github/workflows/ci.yml` and runs existing tests plus a package build.

## Known Limitations

- No hard delete for loaisans, service items, khuyenmais, or nhanviens; use status changes.
- Audit history is stored but not exposed through a dedicated read API.
- ThanhToan gateway behavior is simulated; there is no real bank, card, or MoMo integration.
- Kafka is used for outbox/event relay and demo integration, not as a full distributed microservices platform.
- Pricing rules are still simplified for a course demo and may not cover every real venue khunggio edge case.
- Notifications: Telegram + optional admin email via SMTP (Resend). See [docs/notifications-free-tier.md](docs/notifications-free-tier.md). No SMS/Zalo. Customer email not routed (admin inbox only).
- Authentication uses access tokens only; there is no production-grade refresh-token flow yet.
- This is a modular monolith by design, not a distributed microservices system.
- Docker defaults are demo-friendly. Set strong secrets and review profile exposure for production.



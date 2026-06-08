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
- Frontend: Vercel
- Backend profile: `prod-free`

Render environment variables:

| Variable | Example | Notes |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod-free` | PostgreSQL-only free deployment profile. |
| `PORT` | Render-provided | App binds to `${PORT:8080}`. |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://host/db?sslmode=require` | Use Neon JDBC URL with SSL required. |
| `SPRING_DATASOURCE_USERNAME` | `<neon-user>` | From Neon connection details. |
| `SPRING_DATASOURCE_PASSWORD` | `<neon-password>` | From Neon connection details. |
| `JWT_SECRET` | long random secret | Required in production. |
| `JWT_EXPIRATION` | `PT24H` | ISO-8601 duration. |
| `APP_CORS_ALLOWED_ORIGINS` | `https://your-app.vercel.app` | Comma-separated frontend origins. |
| `OUTBOX_RELAY_ENABLED` | `false` | Disable Kafka relay on free tier. |
| `KAFKA_ENABLED` | `false` | Avoid requiring Kafka on Render free. |
| `REDIS_ENABLED` | `false` | Use no-op lock; PostgreSQL overlap constraint remains authoritative. |
| `DEMO_SEED_ENABLED` | `true` for demo seed | Idempotent. Leave `false` for real data. |
| `SPRING_FLYWAY_ENABLED` | `true` | Let Flyway create/update schema. |
| `SPRINGDOC_ENABLED` | `false` | Swagger disabled by default in prod. |

Neon setup:

1. Create a Neon project and database.
2. Copy the JDBC connection string.
3. Ensure the URL includes `?sslmode=require`.
4. Put datasource URL, username, and password into Render environment variables.
5. Let Flyway run on first deploy.
6. For a seeded demo database, set `DEMO_SEED_ENABLED=true` for first deploy. Set it back to `false` if you do not want future seed updates.

Render free limitations:

- Service may sleep when idle, so first request can be slow.
- Local filesystem is ephemeral.
- `prod-free` runs without Redis/Kafka. LichDat overlap safety still relies on PostgreSQL constraints. Outbox rows persist, but are not relayed until Kafka is enabled.
- This is suitable for a course/demo deployment, not production operations.

## Environment Variables

- `SPRING_PROFILES_ACTIVE`
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `SPRING_DATA_REDIS_HOST`
- `SPRING_DATA_REDIS_PORT`
- `SPRING_KAFKA_BOOTSTRAP_SERVERS`
- `JWT_SECRET`
- `JWT_EXPIRATION`
- `APP_CORS_ALLOWED_ORIGINS`
- `REDIS_ENABLED`
- `KAFKA_ENABLED`
- `OUTBOX_RELAY_ENABLED`
- `DEMO_SEED_ENABLED`
- `SPRINGDOC_ENABLED`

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
- No real email, SMS, or Zalo notification integration yet.
- Authentication uses access tokens only; there is no production-grade refresh-token flow yet.
- There is no real cloud deployment configuration yet, only local Docker/demo setup.
- This is a modular monolith by design, not a distributed microservices system.
- Docker defaults are demo-friendly. Set strong secrets and review profile exposure for production.



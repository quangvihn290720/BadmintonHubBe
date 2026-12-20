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

## Production Deployment (VPS)

Production runs on a VPS with Docker Compose: `deploy/docker-compose.prod.yml` builds and runs PostgreSQL, Redis,
Kafka, the backend, the Angular frontend behind Nginx, and `cloudflared`. Public traffic reaches the stack only through
a Cloudflare Tunnel:

- Frontend: `https://badminton.quangvinh.me`
- API: `https://api-badminton.quangvinh.me`

Secrets live only in `deploy/.env` on the VPS (gitignored, chmod 600). The old Render/Vercel deployment is retired.

The VPS keeps git clones of both repositories side by side in `~/badmintonhub`. Deployment is pull-based:
`deploy/auto-deploy.sh` runs from cron, fetches `main` of both repositories, and when either has new commits it
fast-forwards and runs `docker compose up -d --build`, then waits for the API health check. Install it once with
`crontab -e`:

```
*/5 * * * * $HOME/badmintonhub/BadmintonHubBe/deploy/auto-deploy.sh >> $HOME/badmintonhub/auto-deploy.log 2>&1
```

A push to `main` is therefore live within about five minutes plus build time. Run the script by hand with
`FORCE_DEPLOY=1` to rebuild without new commits. End-to-end checks against production:
`python3 deploy/verify_prod.py --env-file deploy/.env` (on the VPS, so the login-lockout group can reach the backend
directly through Docker).

Test accounts live on the vulnerability demo stack only (`demo-badminton.quangvinh.me`), never on production. Its Postgres is on
tmpfs, so accounts registered by hand disappear whenever the demo stack is recreated. `auto-deploy.sh` re-creates the test
customers after it restarts the demo stack (and when it finds the demo stack running without them), using
`python3 deploy/restore_test_accounts.py`; it only accepts a localhost or `demo-*` target and reads no production secret.
Before each deploy `auto-deploy.sh` also takes a `pg_dump` of production into `~/badmintonhub/backups` (chmod 700, 14 latest
kept) and logs a warning when a `STAFF_*_PASSWORD` is missing, because `StaffCredentialHardening` disables staff accounts
that still use the default password.

## Environment Variables

Local (`dev` / `docker`):

- `SPRING_DATASOURCE_*`, `SPRING_DATA_REDIS_HOST`, `SPRING_KAFKA_BOOTSTRAP_SERVERS`, `JWT_*`

Managed (`prod,prod-managed`, legacy managed-services profile):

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

Existing staff accounts are left as they are on later starts, so a changed password is kept.

It also seeds loaisans, service items, and khuyenmais, including active khuyenmai code `DEV10`.

Seed resources used by the HTTP demo:

- LoaiSans: `COURT-01` through `COURT-10`, with `COURT-09` and `COURT-10` under maintenance (`BAO_TRI_LUOI`)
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



## Production Deploy (VPS + Docker Compose + Cloudflare Tunnel)

See `deploy/`:

- `docker-compose.prod.yml`: postgres, redis, kafka (KRaft), backend, nginx (frontend + API proxy, bound to 127.0.0.1 only), cloudflared (`network_mode: host`).
- `.env.prod.example`: copy to `deploy/.env` (chmod 600, never committed).
- `vps-setup.sh`: one-time Docker + ufw setup (sudo).
- `verify_prod.py`: end-to-end functional + security verification against the public domains.

Audit against the OOAD / Web Security course criteria: `docs/audit-ooad-security.md`.

## Code Style

Java sources are formatted with IntelliJ IDEA using `codestyle/BadmintonHub-IntelliJ.xml` (120 columns, 4-space indent, chop down long argument lists and call chains). Import it via *Settings > Editor > Code Style > Import Scheme*, or run headless:

```
format.bat -s codestyle/BadmintonHub-IntelliJ.xml -r -m *.java badmintonhub-*/src
```

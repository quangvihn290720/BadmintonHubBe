# Security

Overview of the authentication and authorization design as deployed on production. Details and history: [audit-ooad-security.md](audit-ooad-security.md). Before/after attack demo with real results: [security-attack-demo.md](security-attack-demo.md).

The product is called **BadmintonBooking** in the course reports; the code and repositories keep the name BadmintonHub.

## Authentication

- **Staff** log in with `POST /api/v1/auth/login` (username + password). **Customers** register, verify their email, and log in with `POST /api/v1/customer/auth/login` (email + password).
- Passwords are hashed with **BCrypt cost 12** and never returned by any API. Password policy: 8–72 bytes, letters and digits. Staff passwords on production come from `STAFF_*_PASSWORD` (at least 12 characters); `StaffCredentialHardening` disables any account still using a seeded default password. It runs before the web server opens its port, so the default password never works, not even during startup.
- Customer login compares against a dummy BCrypt hash when the email does not exist, so response time does not reveal which emails are registered. `resend-verification` always returns 202.
- Email verification tokens are random, single-use, expire after 24 hours, and only their hash is stored.

## Tokens and sessions

- **Access token:** JWT HS256, TTL 15 minutes, claims `sub`, `role`, `iss`, `jti`, `nbf`, `typ=access` and `sid` (session id). The decoder checks signature, `exp`/`nbf`, `iss`, `typ`, and that `sid` is not revoked. The app refuses to start with a `JWT_SECRET` shorter than 32 bytes.
- **Refresh token:** opaque 256-bit value, only its SHA-256 is stored, TTL 7 days, rotated on every refresh. Reusing an old refresh token revokes the whole family (reuse detection).
- **Logout** (`POST /api/v1/auth/logout`) revokes the refresh token family and writes the `sid` to `RevokedSessionStore` (Redis key `auth:session:revoked:<sid>`, TTL = access token lifetime), so the current access token stops working immediately. Other sessions of the same user keep working. If Redis is down the check fails open and the session ends when the access token expires.
- The Angular app keeps tokens in `localStorage` (known limitation, see below) and refreshes the access token transparently.

## Brute force and abuse

- `RateLimitingFilter` keyed by the real client IP (`CF-Connecting-IP`): login 5/minute, register 10/15 minutes, resend verification email 3/15 minutes, verify 20/15 minutes, whole API 300/minute. Returns `429` with `Retry-After`. Nginx `limit_req` is a coarser outer layer. Rules match the decoded path, so `/auth/%6cogin` counts as `/auth/login`.
- `LoginAttemptGuard` locks logins for 15 minutes after 5 failures in 15 minutes, keyed by **(account, IP)**. Locking by account alone would let anyone lock out the owner (DoS); with the pair, only the guessing IP is locked.
- A customer can hold at most 3 unpaid bookings, so one account cannot block every court.
- A refund cannot exceed the deposit, and its amount is written to the audit log.

## Roles and endpoint authorization

| Role | Access |
|---|---|
| `ADMIN` | Everything, including staff management, customer accounts and email logs |
| `QUAN_LY` | Booking workflows, courts, service items, promotions, reports |
| `THU_NGAN` | Booking workflows and read endpoints |
| `CUSTOMER` | Only `/api/v1/customer/**` |

- Public endpoints: health, staff/customer login, customer register/verify/resend, refresh. Swagger only in the `dev` profile; actuator exposes `health` only.
- **Deny by default:** `anyRequest()` is restricted to staff roles, so a customer token gets `403` on any endpoint not explicitly opened to customers. Unknown roles in a JWT are ignored.
- **Object-level checks (IDOR/BOLA):** the customer is taken from the JWT, never from the request. The booking request still has a `khachhangId` field, but production ignores it; only the vulnerable demo stack reads it. Queries filter by `khachhang_id = :owner`, changes check `isOwnedBy` after loading the row, and someone else's booking returns `404`.
- An admin cannot change their own status or role, and the last active `ADMIN` cannot be disabled or demoted (rows locked with `SELECT … FOR UPDATE`).
- Security failures use the same `ApiResponse` envelope as application errors; error responses never include stack traces or sample credentials.

## Browser-facing protections

- CORS whitelist from `APP_CORS_ALLOWED_ORIGINS` (production: `https://badminton.quangvinh.me`), `allowCredentials=false`. CSRF protection is disabled on purpose: the API is stateless and tokens travel in the `Authorization` header, not in cookies.
- Headers on API and SPA: HSTS (1 year, includeSubDomains), CSP (`default-src 'none'; frame-ancestors 'none'` on the API, a whitelist CSP on the SPA), `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`, `Permissions-Policy`, `Cache-Control: no-store` on API responses.

## Infrastructure

- Only Nginx listens on the host, bound to `127.0.0.1`; public traffic arrives through Cloudflare Tunnel. Postgres, Redis and Kafka stay on the internal Docker network. `ufw` denies incoming traffic except SSH.
- All secrets live only in `deploy/.env` on the VPS (chmod 600, gitignored).

## Known limitations

- Tokens are stored in `localStorage`. An XSS bug would expose them. Mitigations: strict CSP, Angular auto-escaping (no `innerHTML`/`bypassSecurityTrust`), 15-minute access tokens, server-side revocation. Moving the refresh token to an `HttpOnly; Secure; SameSite=Strict` cookie is the next step.
- The local development `docker-compose.yml` publishes Postgres, Redis and Kafka ports on all interfaces for convenience. Production (`deploy/docker-compose.prod.yml`) does not publish them.
- The rate limiter is in memory (single instance). Scaling out needs a shared store such as Redis.
- Disabling a staff account blocks its refresh token at once, but an access token already issued keeps working until it expires (15 minutes at most).
- No MFA for staff accounts yet.

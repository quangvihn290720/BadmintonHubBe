# Security

## Login

Users authenticate with `POST /api/v1/auth/login`. The application verifies the username and BCrypt password hash against the nhanvien credential store.

## JWT

Successful login returns a short-lived JWT access token (default 15 minutes) and a refresh token. The access token contains the nhanvien id as the subject, the username and role claims, and a unique id (`jti`). The JWT secret and expiration are configurable through `JWT_SECRET` and `JWT_EXPIRATION`.

## Refresh Tokens

`POST /api/v1/auth/refresh` with `{"refreshToken": "..."}` (no access token needed) returns a new access token and a new refresh token.

- Refresh tokens are 256 random bits. The server stores only their SHA-256 hash (Redis keys `auth:refresh:*`).
- Every refresh spends the presented token (rotation). Presenting a spent token means it was copied, so the whole session (token family) is revoked and the user must log in again.
- A refresh is refused, and the session revoked, when the nhanvien has been deactivated or deleted since login.
- Lifetime: `REFRESH_TOKEN_EXPIRATION` (default `P7D`).

## Logout

`POST /api/v1/auth/logout` with the access token in `Authorization` and, optionally, `{"refreshToken": "..."}`:

- the access token's `jti` is put on a blacklist (Redis key `auth:access:revoked:<jti>`) until the token would expire, and every request checks it, so the token stops working immediately;
- the refresh token's session is revoked.

Tokens issued before `jti` was added cannot be blacklisted and simply run out.

## BCrypt

Passwords are never returned through APIs. New nhanvien passwords created through admin endpoints are hashed with BCrypt before persistence.

## VaiTros

- `ADMIN`: full demo access, including nhanvien management and reports.
- `QUAN_LY`: lichdat workflows, read endpoints, loaisans, service items, khuyenmais, and reports.
- `THU_NGAN`: lichdat workflows and read endpoints.

## Endpoint Authorization

Public endpoints are limited to health, login and token refresh. Swagger is opened only for the `dev` profile. Admin nhanvien endpoints require `ADMIN`; loaisan, service item, and khuyenmai admin endpoints allow `ADMIN` or `QUAN_LY`; daily revenue reports allow `ADMIN` or `QUAN_LY`.

Security failures are returned with the same `ApiResponse` envelope as application errors. Local frontend origins on ports `4200`, `5173`, and `3000` are allowed by CORS for demo development.



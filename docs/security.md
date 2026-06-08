# Security

## Login

Users authenticate with `POST /api/v1/auth/login`. The application verifies the username and BCrypt password hash against the nhanvien credential store.

## JWT

Successful login returns a JWT access token. The token contains the nhanvien id as the subject and includes the username and role claims. The JWT secret and expiration are configurable through `JWT_SECRET` and `JWT_EXPIRATION`.

## BCrypt

Passwords are never returned through APIs. New nhanvien passwords created through admin endpoints are hashed with BCrypt before persistence.

## VaiTros

- `ADMIN`: full demo access, including nhanvien management and reports.
- `QUAN_LY`: lichdat workflows, read endpoints, loaisans, service items, khuyenmais, and reports.
- `THU_NGAN`: lichdat workflows and read endpoints.

## Endpoint Authorization

Public endpoints are limited to health and login. Swagger is opened only for the `dev` profile. Admin nhanvien endpoints require `ADMIN`; loaisan, service item, and khuyenmai admin endpoints allow `ADMIN` or `QUAN_LY`; daily revenue reports allow `ADMIN` or `QUAN_LY`.

Security failures are returned with the same `ApiResponse` envelope as application errors. Local frontend origins on ports `4200`, `5173`, and `3000` are allowed by CORS for demo development.



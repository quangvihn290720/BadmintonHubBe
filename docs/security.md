# Security

## Login

Users authenticate with `POST /api/v1/auth/login`. The application verifies the username and BCrypt password hash against the employee credential store.

## JWT

Successful login returns a JWT access token. The token contains the employee id as the subject and includes the username and role claims. The JWT secret and expiration are configurable through `JWT_SECRET` and `JWT_EXPIRATION`.

## BCrypt

Passwords are never returned through APIs. New employee passwords created through admin endpoints are hashed with BCrypt before persistence.

## Roles

- `ADMIN`: full demo access, including employee management and reports.
- `MANAGER`: booking workflows, read endpoints, courts, service items, promotions, and reports.
- `CASHIER`: booking workflows and read endpoints.

## Endpoint Authorization

Public endpoints are limited to health and login. Swagger is opened only for the `dev` profile. Admin employee endpoints require `ADMIN`; court, service item, and promotion admin endpoints allow `ADMIN` or `MANAGER`; daily revenue reports allow `ADMIN` or `MANAGER`.

Security failures are returned with the same `ApiResponse` envelope as application errors. Local frontend origins on ports `4200`, `5173`, and `3000` are allowed by CORS for demo development.

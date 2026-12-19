# Architecture

BadmintonHub (called **BadmintonBooking** in the course reports; the code and repositories keep the old name) uses Clean Architecture as a modular monolith. The code is split into Maven modules so dependency direction is explicit, but the application is deployed as one Spring Boot service.

## Modules

- `badmintonhub-domain`: domain entities, value objects, enums, and domain errors. It has no Spring, persistence, Redis, Kafka, web, or security dependency.
- `badmintonhub-application`: use cases, commands, results, and ports. It coordinates business workflows through interfaces and does not depend on adapter implementation details.
- `badmintonhub-adapter-in-web`: REST controllers, request DTOs, response DTOs, and API exception mapping.
- `badmintonhub-adapter-out-persistence`: PostgreSQL, Flyway, JPA entities, repositories, and persistence adapters.
- `badmintonhub-adapter-out-redis`: Redis implementations for lichdat slot locks, revoked sessions, query cache, and notification deduplication.
- `badmintonhub-adapter-out-kafka`: Kafka publisher used by the outbox relay.
- `badmintonhub-adapter-security`: BCrypt password verification, JWT generation/decoding, and the in-memory revoked-session store used when Redis is off.
- `badmintonhub-adapter-in-kafka`: Kafka consumer for booking events (owner notifications).
- `badmintonhub-adapter-out-notification`: Resend email and Telegram adapters.
- `badmintonhub-bootstrap`: Spring Boot entry point, wiring configuration, transaction decorators, `SecurityConfig`, rate limiting and idempotency filters.

## Dependency Direction

Dependencies point inward:

`bootstrap -> adapters -> application -> domain`

Domain code does not know Spring, HTTP, JPA, Kafka, Redis, or JWT. Application services depend on ports, not adapter classes. Adapters translate external concerns into application commands and port implementations.

## Modular Monolith Choice

This project is not a microservices system. LichDat, khuyenmai, thanhtoan, report, audit, and outbox flows share one database and must stay transactionally consistent for the demo. A modular monolith gives clean boundaries without the operational cost of distributed services, network contracts, eventual consistency between services, and separate deployment pipelines.

Kafka is still used, but only as an integration/eventing mechanism behind the outbox pattern. It does not make each module a separate service.


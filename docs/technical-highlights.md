# Technical Highlights

This project is a professional course-level backend. It is intentionally a modular monolith, not a small demo script and not an over-complicated distributed system.

## Clean Architecture / Hexagonal Architecture

The code is split into domain, application, adapter, and bootstrap modules. Domain and application code stay independent from Spring MVC, JPA, Redis, Kafka, and JWT. External tools are connected through ports and adapters.

## Modular Monolith

BadmintonHub deploys as one Spring Boot application. This keeps lichdat, thanhtoan, khuyenmai, audit, and report workflows transactionally consistent while still preserving clear module boundaries. It avoids premature microservices complexity for a course project.

## PostgreSQL As Source Of Truth

PostgreSQL stores the durable business state. Redis improves concurrency handling and Kafka provides event delivery, but PostgreSQL constraints and transactions are the final authority.

## LichDat Overlap Protection

The database has an exclusion constraint that prevents active lichdats for the same loaisan from overlapping in time. This protects the system even when two requests arrive at nearly the same moment.

## Row Locks For Status And Money

Every change to an existing lichdat locks its row first, so a check-in and a cancellation sent at the same time cannot both succeed. See [race-condition-handling.md](race-condition-handling.md).

## Redis Temporary Slot Lock

Before persisting a lichdat, the app uses Redis to place a short-lived lock on the loaisan/time slot. This reduces duplicate concurrent attempts and gives faster feedback, while PostgreSQL remains the final guard.

## Atomic Stock Decrement

Service item stock is reduced with an atomic persistence operation. The system does not allow stock to go below zero under concurrent service-item requests.

## Atomic KhuyenMai Decrement

KhuyenMai usage is decremented only when the khuyenmai is active, not expired, and has remaining quantity. Concurrent requests cannot spend the same khuyenmai quantity twice.

## Idempotency Keys

Critical write endpoints support `Idempotency-Key`. If the frontend retries the same request, the backend returns the stored response instead of creating duplicate lichdats, service items, checkouts, or cancellations.

## Kafka Outbox Pattern

LichDat events are first written to an outbox table in the same transaction as the lichdat change. A relay publishes those events to Kafka later. This avoids the classic problem where the database commit succeeds but Kafka publish fails, or the reverse.

## JWT And VaiTro Authorization

Login returns a JWT. Endpoints are protected by roles: admin, manager, cashier, and customer. Swagger supports Bearer JWT authorization for manual demo calls.

## Audit Logs

Important admin and lifecycle actions are recorded in audit logs. This gives the system traceability for demo review and operational troubleshooting.

## Daily Revenue Report

The report aggregates lichdat revenue, service revenue, deposits, final thanhtoans, refunds, discounts, lichdat counts, and thanhtoan-method breakdowns. It is useful for both presentation and real operational review.

## Dockerized Local Environment

Docker Compose starts PostgreSQL, Redis, Kafka, and optionally the app container. This makes the project easier to demonstrate consistently on another machine.

## Swagger/OpenAPI

Swagger is enabled for the dev profile. It documents endpoints and lets the presenter authorize with a JWT and run API calls from the browser.


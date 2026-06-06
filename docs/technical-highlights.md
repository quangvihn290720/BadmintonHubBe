# Technical Highlights

This project is a professional course-level backend. It is intentionally a modular monolith, not a small demo script and not an over-complicated distributed system.

## Clean Architecture / Hexagonal Architecture

The code is split into domain, application, adapter, and bootstrap modules. Domain and application code stay independent from Spring MVC, JPA, Redis, Kafka, and JWT. External tools are connected through ports and adapters.

## Modular Monolith

BadmintonHub deploys as one Spring Boot application. This keeps booking, payment, promotion, audit, and report workflows transactionally consistent while still preserving clear module boundaries. It avoids premature microservices complexity for a course project.

## PostgreSQL As Source Of Truth

PostgreSQL stores the durable business state. Redis improves concurrency handling and Kafka provides event delivery, but PostgreSQL constraints and transactions are the final authority.

## Booking Overlap Protection

The database has an exclusion constraint that prevents active bookings for the same court from overlapping in time. This protects the system even when two requests arrive at nearly the same moment.

## Redis Temporary Slot Lock

Before persisting a booking, the app uses Redis to place a short-lived lock on the court/time slot. This reduces duplicate concurrent attempts and gives faster feedback, while PostgreSQL remains the final guard.

## Atomic Stock Decrement

Service item stock is reduced with an atomic persistence operation. The system does not allow stock to go below zero under concurrent service-item requests.

## Atomic Promotion Decrement

Promotion usage is decremented only when the promotion is active, not expired, and has remaining quantity. Concurrent requests cannot spend the same promotion quantity twice.

## Idempotency Keys

Critical write endpoints support `Idempotency-Key`. If the frontend retries the same request, the backend returns the stored response instead of creating duplicate bookings, service items, checkouts, or cancellations.

## Kafka Outbox Pattern

Booking events are first written to an outbox table in the same transaction as the booking change. A relay publishes those events to Kafka later. This avoids the classic problem where the database commit succeeds but Kafka publish fails, or the reverse.

## JWT And Role Authorization

Login returns a JWT. Endpoints are protected by roles: admin, manager, and cashier. Swagger supports Bearer JWT authorization for manual demo calls.

## Audit Logs

Important admin and lifecycle actions are recorded in audit logs. This gives the system traceability for demo review and operational troubleshooting.

## Daily Revenue Report

The report aggregates booking revenue, service revenue, deposits, final payments, refunds, discounts, booking counts, and payment-method breakdowns. It is useful for both presentation and real operational review.

## Dockerized Local Environment

Docker Compose starts PostgreSQL, Redis, Kafka, and optionally the app container. This makes the project easier to demonstrate consistently on another machine.

## Swagger/OpenAPI

Swagger is enabled for the dev profile. It documents endpoints and lets the presenter authorize with a JWT and run API calls from the browser.

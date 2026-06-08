# Event-Driven Outbox

BadmintonHub uses a transactional outbox for lichdat events.

## Outbox Table

Business transactions write domain data and an `outbox_events` row in the same PostgreSQL transaction. If the transaction commits, both the business state and pending event exist. If it rolls back, neither exists.

## Kafka Relay

The relay polls pending or retryable outbox rows, publishes each event to Kafka, and marks the row `PUBLISHED` after a successful publish. Failed publishes are marked for retry instead of being deleted.

## Why Not Publish Kafka Directly In The Transaction

Publishing directly to Kafka inside a database transaction can leave the system inconsistent: the Kafka publish may succeed while the database rolls back, or the database may commit while Kafka publish fails. The outbox pattern avoids that split-brain behavior by making PostgreSQL the durable handoff point.

## Event Examples

- LichDat created
- LichDat checked in
- Service item added
- KhuyenMai applied
- LichDat checked out
- LichDat cancelled with optional refund

The event topic is configured as `badmintonhub.lichdat.events`.


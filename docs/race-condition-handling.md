# Race Condition Handling

PostgreSQL is the source of truth. Redis and application checks improve user experience and reduce contention, but database constraints and atomic SQL updates protect correctness.

## Court Time Overlap

The booking schema uses a PostgreSQL exclusion constraint on `(court_id, tsrange(start_time, end_time, '[)'))` for active booking states. This prevents two active bookings from occupying the same court/time interval even if concurrent requests pass application-level checks.

## Redis Slot Lock

Before creating a booking, the application uses Redis as a short-lived slot lock. This reduces duplicate concurrent attempts for the same court and time range. If Redis is unavailable or a race still happens, PostgreSQL remains the final guard.

## Atomic Stock Decrement

Service item stock is decremented in persistence with a condition that prevents stock from going below zero. This protects service item checkout under concurrent requests.

## Atomic Promotion Decrement

Promotion quantity is decremented only when the promotion is active, not expired, and has remaining quantity. Concurrent requests cannot consume the same remaining unit twice.

## Idempotency Keys

Critical write endpoints support `Idempotency-Key`. Replaying the same key and identical request returns the stored response. Reusing the key with a different body returns a conflict, preventing accidental duplicate bookings, service-item additions, checkouts, or cancellations from client retries.

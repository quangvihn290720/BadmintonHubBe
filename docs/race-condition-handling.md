# Race Condition Handling

PostgreSQL is the source of truth. Redis and application checks improve user experience and reduce contention, but database constraints and atomic SQL updates protect correctness.

## LoaiSan Time Overlap

The lichdat schema uses a PostgreSQL exclusion constraint on `(loaisan_id, tsrange(start_time, end_time, '[)'))` for active lichdat states. This prevents two active lichdats from occupying the same loaisan/time interval even if concurrent requests pass application-level checks.

## Redis Slot Lock

Before creating a lichdat, the application uses Redis as a short-lived slot lock. This reduces duplicate concurrent attempts for the same loaisan and time range. If Redis is unavailable or a race still happens, PostgreSQL remains the final guard.

## Atomic Stock Decrement

Service item stock is decremented in persistence with a condition that prevents stock from going below zero. This protects service item checkout under concurrent requests.

## Atomic KhuyenMai Decrement

KhuyenMai quantity is decremented only when the khuyenmai is active, not expired, and has remaining quantity. Concurrent requests cannot consume the same remaining unit twice.

## Idempotency Keys

Critical write endpoints support `Idempotency-Key`. Replaying the same key and identical request returns the stored response. Reusing the key with a different body returns a conflict, preventing accidental duplicate lichdats, service-item additions, checkouts, or cancellations from client retries.


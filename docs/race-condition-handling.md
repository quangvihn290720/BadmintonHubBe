# Race Condition Handling

PostgreSQL is the source of truth. Redis and application checks improve user experience and reduce contention, but database constraints and atomic SQL updates protect correctness.

## LoaiSan Time Overlap

The lichdat schema uses a PostgreSQL exclusion constraint on `(loaisan_id, tsrange(start_time, end_time, '[)'))` for active lichdat states. This prevents two active lichdats from occupying the same loaisan/time interval even if concurrent requests pass application-level checks.

## Redis Slot Lock

Before creating a lichdat, the application uses Redis as a short-lived slot lock. This reduces duplicate concurrent attempts for the same loaisan and time range. If Redis is unavailable or a race still happens, PostgreSQL remains the final guard.

The Redis key covers one exact time range, so it does not catch ranges that only partly overlap. The exclusion constraint does. When two lichdats are rescheduled into the same slot at the same moment, PostgreSQL may report a deadlock; the API returns it as `409 BOOKING_TIME_CONFLICT`.

## Row Lock On Lichdat Changes

Check-in, service items, khuyenmai, check-out, cancel, reschedule, deposit confirmation and deposit expiry all read the lichdat with `findByIdForUpdate` (`SELECT … FOR UPDATE`) inside the write transaction. Without it, two requests could read the same row and the later save would overwrite the earlier one. Before this change, adding 10 service items at once left only one of them in the total.

`LichDatRowLockIT` covers this against a real PostgreSQL. Read-only queries still use `findById`.

The customer account row is locked the same way while counting unpaid online lichdats, so parallel requests cannot exceed the limit of 3.

## Atomic Stock Decrement

Service item stock is decremented in persistence with a condition that prevents stock from going below zero. This protects service item checkout under concurrent requests.

## Atomic KhuyenMai Decrement

KhuyenMai quantity is decremented only when the khuyenmai is active, not expired, and has remaining quantity. Concurrent requests cannot consume the same remaining unit twice.

## Idempotency Keys

Critical write endpoints support `Idempotency-Key`. Replaying the same key and identical request returns the stored response. Reusing the key with a different body returns a conflict, preventing accidental duplicate lichdats, service-item additions, checkouts, or cancellations from client retries.


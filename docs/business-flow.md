# Business Flow

## Create Booking

A cashier, manager, or admin creates a booking for a court and time range. The application checks the court, calculates initial court pricing, persists the booking, records a deposit payment when present, and writes an outbox event.

## Deposit

Deposit amount and payment method are accepted on booking creation. Deposits are included in the daily report and subtracted from the final checkout amount.

## Promotion

An active promotion can be applied before checkout. The system validates expiry, status, remaining quantity, and booking state, then stores the discount and decrements promotion quantity atomically.

## Check-In

Check-in moves a deposited booking into `PLAYING`. The authenticated employee is recorded as the actor for authorization and audit purposes.

## Service Item

Cashier staff can add service items while the booking is active. Stock is decremented atomically and the booking service total is recalculated.

## Check-Out

Checkout captures the actual end time, computes final court amount, overtime, service total, discount, deposit offset, and final payment. The booking becomes `COMPLETED` when the workflow finishes.

## Cancellation And Refund

A booking can be cancelled with a reason and optional refund payment. Cancelled bookings no longer block the court/time overlap rule.

## Daily Report

The daily revenue report aggregates court amount, service amount, deposits, final payments, refunds, discounts, booking counts, and signed payment-method breakdowns for presentation and reconciliation.

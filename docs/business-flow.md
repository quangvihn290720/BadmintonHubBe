# Business Flow

## Create LichDat

A cashier, manager, or admin creates a lichdat for a loaisan and time range. Customers do the same from the online portal. The application checks the loaisan, calculates initial loaisan khunggio, persists the lichdat, records a deposit thanhtoan when present, and writes an outbox event.

## Deposit

The minimum deposit is 30% of the estimated court fee, rounded to the đồng (`DepositPolicy`, configurable with `BOOKING_DEPOSIT_PERCENT`).

- **At the counter:** the deposit is collected when the lichdat is created. The backend rejects anything below the minimum. The lichdat starts in `DA_COC`.
- **Online:** the lichdat starts in `CHO_COC` and holds the slot for 10 minutes. The backend computes the amount and issues a QR code. Once the deposit is confirmed the lichdat moves to `DA_COC`; otherwise a scheduled job cancels it. A customer can hold at most 3 unpaid lichdats at a time.

Deposits are included in the daily report and subtracted from the final checkout amount.

## KhuyenMai

An active khuyenmai can be applied before checkout. The system validates expiry, status, remaining quantity, and lichdat state, then stores the discount and decrements khuyenmai quantity atomically. Each lichdat accepts one khuyenmai.

## Reschedule

Only a `DA_COC` lichdat can move to another court or time. The overlap check runs again, and the price multiplier is taken from the new time slot.

## Check-In

Check-in moves a deposited lichdat into `DANG_CHOI`. The authenticated nhanvien is recorded as the actor for authorization and audit purposes. Customers can check themselves in from 30 minutes before to 15 minutes after the start time.

## Service Item

Cashier staff can add service items while the lichdat is active. Stock is decremented atomically and the lichdat service total is recalculated.

## Check-Out

Checkout captures the actual end time, computes final loaisan amount, overtime, service total, discount, deposit offset, and final thanhtoan. The lichdat becomes `HOAN_THANH` when the workflow finishes. The end time must be after the start time.

Overtime is billed per hour: a remainder of up to 15 minutes is free, 16–40 minutes count as 30, and more than 40 count as a full hour. For example, 75 minutes over is billed as 60, 100 as 90, and 180 as 180. The multiplier is the one in effect at check-out.

VIP points are based on court fee + overtime + services − discount. The deposit is already part of the court fee.

## Cancellation And Refund

- **Staff** can cancel a `CHO_COC` or `DA_COC` lichdat with a reason and an optional refund, which cannot exceed the deposit.
- **Customers** can cancel online at any time before paying the deposit. After paying, they can cancel up to 2 hours before the start time and **lose the deposit**.

Cancelled lichdats no longer block the loaisan/time overlap rule.

## Daily Report

The daily revenue report aggregates loaisan amount, service amount, deposits, final thanhtoans, refunds, discounts, lichdat counts, and signed thanhtoan-method breakdowns for presentation and reconciliation.



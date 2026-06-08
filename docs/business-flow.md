# Business Flow

## Create LichDat

A cashier, manager, or admin creates a lichdat for a loaisan and time range. The application checks the loaisan, calculates initial loaisan khunggio, persists the lichdat, records a deposit thanhtoan when present, and writes an outbox event.

## Deposit

Deposit amount and thanhtoan method are accepted on lichdat creation. Deposits are included in the daily report and subtracted from the final checkout amount.

## KhuyenMai

An active khuyenmai can be applied before checkout. The system validates expiry, status, remaining quantity, and lichdat state, then stores the discount and decrements khuyenmai quantity atomically.

## Check-In

Check-in moves a deposited lichdat into `DANG_CHOI`. The authenticated nhanvien is recorded as the actor for authorization and audit purposes.

## Service Item

Cashier staff can add service items while the lichdat is active. Stock is decremented atomically and the lichdat service total is recalculated.

## Check-Out

Checkout captures the actual end time, computes final loaisan amount, overtime, service total, discount, deposit offset, and final thanhtoan. The lichdat becomes `HOAN_THANH` when the workflow finishes.

## Cancellation And Refund

A lichdat can be cancelled with a reason and optional refund thanhtoan. Cancelled lichdats no longer block the loaisan/time overlap rule.

## Daily Report

The daily revenue report aggregates loaisan amount, service amount, deposits, final thanhtoans, refunds, discounts, lichdat counts, and signed thanhtoan-method breakdowns for presentation and reconciliation.



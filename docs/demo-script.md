# Demo Script

## Start

1. Start infrastructure only: `docker compose up -d`
2. Start the app from IntelliJ with `dev` profile, or run the app container: `docker compose --profile app up -d --build`
3. Open health: `http://localhost:8080/api/v1/health`
4. Open Swagger in dev profile: `http://localhost:8080/swagger-ui.html`
5. Open IntelliJ HTTP file: `http/badmintonhub-demo.http`

The HTTP file uses seeded IDs for a predictable demo. If you rerun the same full flow against the same database, either change the date/idempotency variables at the top of the file or reset the local database volume.

## Endpoint Order

1. Login as admin. Expected: JWT with role `ADMIN`.
2. Login as cashier. Expected: JWT with role `THU_NGAN`.
3. List loaisans. Expected: seeded loaisans `A01`, `A02`, `A03`.
4. List service items. Expected: seeded water, sports drink, racket rental.
5. List available khuyenmais. Expected: `DEV10` appears, expired/inactive demo codes do not.
6. Create lichdat with `Idempotency-Key`. Expected: lichdat id and status.
7. Repeat create lichdat with the same key and body. Expected: same stored response, no duplicate lichdat.
8. Apply khuyenmai. Expected: discount is attached and khuyenmai remaining quantity decreases once.
9. Check in lichdat. Expected: status becomes `DANG_CHOI`.
10. Add service item with `Idempotency-Key`. Expected: service total increases and stock decreases.
11. Repeat service item request with the same key. Expected: same stored response, stock does not decrease again.
12. Check out with `Idempotency-Key`. Expected: lichdat becomes `HOAN_THANH` and final thanhtoan is created.
13. Repeat checkout with the same key. Expected: same stored response.
14. Call daily revenue report. Expected: loaisan, service, deposit, final thanhtoan, discount, and net revenue totals reflect the completed lichdat.
15. Call schedule by date. Expected: lichdat appears for the demo date.
16. Try daily report as cashier. Expected: `403 Forbidden`.
17. Show admin CRUD endpoints for loaisans, service items, khuyenmais, and nhanviens.

## Outbox And Audit

After lichdat operations, inspect PostgreSQL tables:

```sql
select event_type, status, created_at, published_at from outbox_events order by created_at desc;
select action, entity_type, entity_id, created_at from audit_logs order by created_at desc;
```

Expected: outbox rows eventually become `PUBLISHED`; audit rows exist for admin and lifecycle actions.

## Manual Smoke Checklist

- [ ] PostgreSQL, Redis, and Kafka start.
- [ ] App starts with `dev` or `docker,dev` profile.
- [ ] Health endpoint returns 200.
- [ ] Swagger opens.
- [ ] Login returns JWT.
- [ ] Create lichdat works.
- [ ] Replaying the same `Idempotency-Key` does not duplicate lichdat.
- [ ] Apply khuyenmai decreases quantity once.
- [ ] Check-in changes status to `DANG_CHOI`.
- [ ] Add service item decreases stock once.
- [ ] Check-out creates final thanhtoan.
- [ ] Daily report shows revenue.
- [ ] Kafka outbox rows become `PUBLISHED`.
- [ ] Audit rows exist.
- [ ] Cashier cannot access admin nhanvien or report endpoints.



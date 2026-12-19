# Demo Script

## Start

1. Start infrastructure only: `docker compose up -d`
2. Start the app from IntelliJ with `dev` profile, or run the app container: `docker compose --profile app up -d --build`
3. Open health: `http://localhost:8080/api/v1/health`
4. Open Swagger in dev profile: `http://localhost:8080/swagger-ui.html`
5. Open IntelliJ HTTP file: `http/badmintonhub-demo.http`

The HTTP file uses seeded IDs for a predictable demo. Its `admin123` passwords only exist on a local database or the vulnerable demo stack; production rotates them (see [security.md](security.md)). If you rerun the same full flow against the same database, either change the date/idempotency variables at the top of the file or reset the local database volume.

## Endpoint Order

1. Login as admin. Expected: JWT with role `ADMIN`.
2. Login as cashier. Expected: JWT with role `THU_NGAN`.
3. List loaisans. Expected: seeded loaisans `COURT-01` to `COURT-10` (two under maintenance).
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

## Demo bảo mật trước hội đồng (môn Bảo mật web)

Chi tiết stack demo và kết quả: [security-attack-demo.md](security-attack-demo.md). Thời lượng khoảng 6 phút.

**Chuẩn bị (trước giờ bảo vệ ít nhất 30 phút):**

1. SSH vào VPS, bật stack demo: `cd ~/badmintonhub/BadmintonHubBe/deploy && docker compose -f docker-compose.demo.yml --env-file .env up -d`, chờ `docker compose -f docker-compose.demo.yml ps` báo healthy.
2. Trình duyệt: đăng nhập Cloudflare Access cho `https://demo-badminton.quangvinh.me` sẵn; mở tab `https://badminton.quangvinh.me/login` bên cạnh.
3. Chạy thử script một lần để chắc mọi thứ chạy (`python3 deploy/attack_demo.py --env-file deploy/.env`), rồi **chờ ít nhất 1 phút** trước khi demo thật để rate limit production về 0.
4. Phương án dự phòng khi mạng lỗi: quay màn hình một lần chạy hoàn chỉnh; mở sẵn `deploy/reports/attack_demo_*.md`.

**Trình tự trước hội đồng:**

| Bước | Thao tác | Điều cần chỉ cho hội đồng |
|---|---|---|
| 1 | Tab demo: đăng nhập nhân viên `admin` / `admin123` | Vào được dashboard: mật khẩu mặc định (#7) |
| 2 | Tab production: đăng nhập `admin` / `admin123` | Bị từ chối: production đã xoay mật khẩu |
| 3 | Terminal VPS: `python3 deploy/attack_demo.py --env-file deploy/.env` | Vừa chạy vừa giải thích: cùng một script, cùng một image, chỉ khác công tắc cấu hình |
| 4 | Đọc bảng kết quả, nhấn mạnh #1 (18 lần đoán được / bị chặn lần 4), #3 (200 / 401), #4 (200 / 404), #6 (lộ SĐT / 403) | 8/8 khai thác được ở TRƯỚC, bị chặn ở SAU |
| 5 | `curl -sI http://127.0.0.1:3001/ \| grep -iE "frame\|content-security"` rồi `curl -sI https://badminton.quangvinh.me/ \| grep -iE "frame\|content-security"` | Demo không có header chống nhúng iframe; production có `X-Frame-Options: DENY` và CSP `frame-ancestors` (#8) |

**Sau buổi bảo vệ:** tắt stack demo: `docker compose -f docker-compose.demo.yml --env-file .env down`.


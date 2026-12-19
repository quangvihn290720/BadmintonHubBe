# Demo tấn công TRƯỚC / SAU khi vá (môn Bảo mật web)

Tài liệu này mô tả cách nhóm chứng minh bằng chạy thật rằng các biện pháp bảo mật của BadmintonBooking (tên trong mã nguồn: BadmintonHub) chặn được tấn công. Cùng một kịch bản tấn công được chạy lên hai hệ thống:

| | Hệ thống | Địa chỉ |
|---|---|---|
| **TRƯỚC** | Stack demo bật lại các lỗ hổng đã vá | `https://demo-badminton.quangvinh.me` (FE và API `/api/v1`), chắn sau Cloudflare Access |
| **SAU** | Production đã vá | `https://api-badminton.quangvinh.me` (API), `https://badminton.quangvinh.me` (FE) |

## 1. Kết quả (chạy ngày 10/12/2026 trên VPS)

**8/8 lỗ hổng khai thác được ở bản TRƯỚC và bị chặn ở bản SAU.** Báo cáo gốc: [`deploy/reports/attack_demo_20261210-235500.md`](../deploy/reports/attack_demo_20261210-235500.md), có nhật ký từng request.

| # | Lỗ hổng (OWASP) | TRƯỚC: khai thác được | SAU: bị chặn | Biện pháp đã áp dụng |
|---|---|---|---|---|
| 1 | Brute-force mật khẩu đăng nhập (A07) | Đoán đúng `Password123` sau 18 lần thử từ danh sách 20 mật khẩu phổ biến | `[401, 401, 401, 429]`: chặn từ lần thứ 4 | `RateLimitingFilter` (login 5/phút/IP, trả `429` + `Retry-After`), `LoginAttemptGuard`, BCrypt cost 12 |
| 2 | Lạm dụng khóa tài khoản để DoS chủ tài khoản (A07) | Kẻ tấn công sai 5 lần → chủ tài khoản đăng nhập từ IP khác bị `429` | Chủ tài khoản từ IP khác vẫn `200` | `LoginAttemptGuard` khóa theo cặp **(tài khoản, IP)**, không theo riêng tài khoản |
| 3 | Access token còn dùng được sau khi đăng xuất (A07) | Đăng xuất rồi dùng lại access token cũ → `200` | → `401 Invalid or expired token` | JWT có claim `sid`; logout ghi `sid` vào `RevokedSessionStore` (Redis), decoder từ chối phiên đã thu hồi |
| 4 | IDOR: xem / hủy đơn của khách khác (A01, API1) | Khách B xem đơn của A → `200`, hủy đơn của A → `200 DA_HUY` | Cả hai → `404 Booking not found` | Chủ sở hữu lấy từ JWT, mọi truy vấn có `khachhang_id = :owner`, trả 404 để không lộ sự tồn tại |
| 5 | Mass assignment: đặt sân dưới tên người khác (A01/A08, API3) | B gửi `khachhangId` của A → đơn nằm trong danh sách của A | Đơn vẫn thuộc về B | Server bỏ qua `khachhangId` do client gửi, chủ đơn luôn lấy từ JWT. Trường này còn trong DTO để stack demo bật lại được lỗ hổng |
| 6 | Token khách gọi API của nhân viên (A01, API5) | `GET /khachhangs` → `200`, lộ 5 bản ghi có SĐT/email; báo cáo doanh thu → `200` | Cả hai → `403 Access is denied` | Vai trò `CUSTOMER` chỉ vào `/api/v1/customer/**`; deny-by-default cho mọi endpoint còn lại |
| 7 | Mật khẩu mặc định `admin/admin123` (A07) | Đăng nhập → `200` | → `401 Invalid credentials` | `StaffCredentialHardening` xoay mật khẩu từ biến môi trường `STAFF_*_PASSWORD` (≥ 12 ký tự), vô hiệu hóa tài khoản còn dùng mật khẩu mặc định |
| 8 | Thiếu header chống clickjacking (A05) | Trang FE nhúng được vào `<iframe>` của site lạ | Bị chặn bởi `X-Frame-Options: DENY` / CSP `frame-ancestors 'none'` | Nginx production và Spring Security gửi đủ header bảo mật (HSTS, CSP, nosniff, Referrer-Policy...) |

> Báo cáo gốc ngày 10/12 dùng cách đánh số cũ (1, 2, 3, 5, 6, 7, 8, 9). Từ ngày 11/12 script đánh số liền 1–8 như bảng trên; nội dung từng kịch bản không đổi.

### Ghi chú trung thực về lỗ hổng #8 và CORS

Ban đầu kịch bản #8 tên là "CORS mọi origin + thiếu header chống clickjacking". Phần CORS **không chứng minh được** khác biệt TRƯỚC/SAU:

- TRƯỚC: preflight `OPTIONS` từ `https://evil.example.com` nhận `403` từ **trang lỗi của Cloudflare**. Cloudflare Access chặn preflight (preflight không mang service token) trước khi request tới backend, dù backend demo đã mở CORS `*`.
- SAU: nhận `403 Invalid CORS request` từ Spring, đúng như mong đợi với whitelist `APP_CORS_ALLOWED_ORIGINS`.

Vì vậy từ 11/12 kịch bản #8 chỉ chấm phần clickjacking; kết quả preflight CORS vẫn được in ra để tham khảo. Ngoài ra, với API này CORS `*` gần như không khai thác được: token đi trong header `Authorization` (không dùng cookie) và `allowCredentials=false`, nên trang web lạ không có token của nạn nhân để gửi kèm. Whitelist origin vẫn được giữ ở production như một lớp phòng thủ chiều sâu.

## 2. Stack demo lỗ hổng được dựng thế nào

- **Cùng image với production** (`badmintonhub-backend:latest`, `badmintonhub-frontend:latest`). Không có nhánh code "lỗi" riêng: các lỗ hổng được bật lại bằng công tắc `BADMINTONHUB_VULN_DEMO_*` (record `DemoVulnerabilities`, mặc định tắt hết). Vì vậy "SAU" đúng là code đang chạy production, chỉ khác cấu hình.
- **Chốt an toàn:** `DemoVulnerabilityConfiguration` từ chối khởi động nếu bật bất kỳ công tắc nào mà tên database không kết thúc bằng `_demo`. Không thể bật nhầm lỗ hổng trên production.
- **Cô lập:** `deploy/docker-compose.demo.yml` có Postgres (tmpfs), Redis, mạng Docker và `DEMO_JWT_SECRET` riêng, không có Resend key, giới hạn RAM/CPU, chỉ mở `127.0.0.1:3001` cho Cloudflare Tunnel.
- **Chắn sau Cloudflare Access:** chỉ người được cấp quyền (hoặc script có service token) mới vào được stack demo.
- Công tắc và lỗ hổng tương ứng:

| Biến môi trường | Lỗ hổng |
|---|---|
| `RATE_LIMIT_LOGIN_PER_MINUTE=1000` + `BADMINTONHUB_VULN_DEMO_BRUTE_FORCE` | #1 |
| `BADMINTONHUB_VULN_DEMO_LOCKOUT_PER_ACCOUNT` | #2 |
| `BADMINTONHUB_VULN_DEMO_TOKEN_AFTER_LOGOUT` | #3 |
| `BADMINTONHUB_VULN_DEMO_IDOR` | #4 |
| `BADMINTONHUB_VULN_DEMO_MASS_ASSIGNMENT` | #5 |
| `BADMINTONHUB_VULN_DEMO_BROKEN_ACCESS_CONTROL` | #6 |
| `STAFF_HARDENING_ENABLED=false` | #7 |
| `BADMINTONHUB_VULN_DEMO_WEAK_BROWSER_SECURITY` + `deploy/nginx/demo.conf.template` | #8 |

## 3. Cách chạy

Trên VPS (cần chạy trên VPS để có "IP khác" cho kịch bản #2, bằng cách gọi thẳng backend trong mạng Docker):

```bash
cd ~/badmintonhub/BadmintonHubBe
(cd deploy && docker compose -f docker-compose.demo.yml --env-file .env up -d)   # bật stack demo
python3 deploy/attack_demo.py --env-file deploy/.env                             # chạy cả 8 kịch bản
python3 deploy/attack_demo.py --env-file deploy/.env --only 4,5,6                # chỉ vài kịch bản
(cd deploy && docker compose -f docker-compose.demo.yml --env-file .env down)    # tắt sau buổi demo
```

Postgres của stack demo chạy trên tmpfs: mỗi lần khởi động lại là dữ liệu mẫu mới (có `admin/admin123`).

`deploy/.env` cần `STAFF_ADMIN_PASSWORD`, `CF_ACCESS_CLIENT_ID`, `CF_ACCESS_CLIENT_SECRET`, `DEMO_JWT_SECRET`. Secret chỉ nằm trong file này trên VPS, không commit.

Kết quả: bảng trên console và `deploy/reports/attack_demo_<thời gian>.md`. Trên production, script tạo vài khách test (email `@resend.dev`) và nhân viên tạm `attack-victim-<số>`, sau đó khóa nhân viên tạm lại.

Kịch bản demo trước hội đồng: xem [demo-script.md](demo-script.md), mục "Demo bảo mật trước hội đồng".

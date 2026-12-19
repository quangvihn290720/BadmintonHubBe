# BadmintonHub: audit theo 2 đồ án (OOAD và Bảo mật ứng dụng Web)

Ngày audit: 08/12/2026. Phạm vi: `BadmintonHubBe` (Spring Boot 4, Java 25, Clean Architecture) và `BadmintonHubFe` (Angular 21).

Ký hiệu trạng thái:

- **Đạt**: đã có sẵn trước khi audit.
- **Đã fix**: thiếu hoặc lỗi, đã sửa hoặc bổ sung trong đợt này.
- **Ngoài phạm vi**: chưa làm, có ghi chú lý do.

---

## 1. Môn Phân tích và Thiết kế hướng đối tượng (OOAD)

### 1.1 Ánh xạ Domain Model sang Database Schema

| Khái niệm domain | Lớp domain / VO | Bảng DB | Trạng thái |
|---|---|---|---|
| User (nhân viên) | `NhanVienCredential`, `VaiTro` (ADMIN/QUAN_LY/THU_NGAN) | `nhanviens` | Đạt |
| User (khách hàng tự phục vụ) | `CustomerAccount`, `EmailAddress`, `PasswordPolicy`, `TrangThaiTaiKhoan` | `customer_accounts`, `email_verification_tokens` (+ `khachhangs`) | **Đã fix**: trước đây khách không có tài khoản |
| Court | `LoaiSanId`, `TrangThaiVanHanh` | `loaisans` | Đạt |
| TimeSlot | `TimeRange` (VO bất biến, tự kiểm tra start < end, `overlaps`) + khung giá `khung_gio` | `lichdats.start_time/end_time`, `khung_gio` | Đạt |
| Booking | Aggregate `LichDat` | `lichdats` (+ EXCLUDE constraint chống chồng lịch) | Đạt, State pattern **Đã fix** |
| Payment | `ThanhToan`, `PhuongThuc`, `LoaiGiaoDich`; payment intent | `thanh_toan`, `payment_intents` | Đạt |
| CheckIn | Chuyển trạng thái `DA_COC → DANG_CHOI` + `audit_logs(BOOKING_CHECKED_IN)` | `lichdats.status`, `audit_logs` | Đạt. Đã bổ sung **self check-in** cho khách |
| Session / Token | `TokenSubject`, `RefreshTokenService` | `refresh_tokens` | **Đã fix** |
| Notification | `VerificationEmailRequested`, `CustomerBookingNotification` | `email_notification_logs` | **Đã fix** |

### 1.2 Nguyên lý hướng đối tượng

| Tiêu chí | Hiện thực | Trạng thái |
|---|---|---|
| Đóng gói | `LichDat` và `CustomerAccount` giữ trạng thái private, chỉ đổi qua hành vi nghiệp vụ (`checkIn()`, `cancel()`, `verifyEmail()`, `ensureCanLogin()`). `Money`, `TimeRange`, `EmailAddress` là VO bất biến và tự validate. | Đạt + bổ sung |
| Kế thừa | `BusinessException extends RuntimeException`. Các State và Strategy hiện thực interface chung; dùng `default` method làm hành vi mặc định (từ chối chuyển trạng thái) để lớp con chỉ override phần hợp lệ. | Đạt |
| Đa hình | `LichDatState` (4 lớp), `PricingStrategy` (2 lớp), các adapter của port (`NotificationPort`, `TransactionalEmailPort`, `LichDatSlotLockPort`: Redis hoặc no-op) | **Đã fix** (State, Strategy) |
| Kiến trúc | Hexagonal (Ports & Adapters), application không phụ thuộc Spring; Decorator `Transactional*UseCase` bọc ranh giới transaction | Đạt |

### 1.3 Design Patterns

| Pattern | Vị trí | Trạng thái |
|---|---|---|
| **State**: vòng đời Booking | `domain/lichdat/state/LichDatState`, `DaCocState`, `DangChoiState`, `HoanThanhState`, `DaHuyState`. `LichDat` ủy quyền cho `state()` thay vì `if/else` theo enum. | **Đã fix** (trước đây chỉ có enum + if/else) |
| **Strategy**: tính giá | `application/lichdat/pricing/PricingStrategy`, `KhungGioSlotPricingStrategy` (giá cơ bản × giờ × hệ số khung giờ), `OvertimeRoundingPricingStrategy` (phụ thu lố giờ theo từng giờ, xem mục 13). `LichDatPricingCalculator` là Context. | **Đã fix** (trước đây tính giá trong 1 class) |
| **Observer / Event**: gửi email Resend | `DomainEventPublisher` (Subject port) → `SpringDomainEventPublisher` → `CustomerEmailNotificationListener` (`@TransactionalEventListener(AFTER_COMMIT)` + `@Async`) → `ResendTransactionalEmailAdapter`. Có sẵn từ trước: Transactional Outbox + Kafka cho thông báo chủ sân. | **Đã fix** (email cho khách) + Đạt (outbox) |
| Decorator | `Transactional*UseCase` | Đạt |
| Repository / Adapter | Các `*RepositoryAdapter`, `*JdbcAdapter` | Đạt |

### 1.4 Nghiệp vụ cốt lõi

| Nghiệp vụ | Cơ chế | Trạng thái |
|---|---|---|
| Chống trùng lịch (race condition) | 3 lớp: (1) Redis slot lock (SET NX, TTL); (2) kiểm tra chồng lấn trong transaction; (3) **PostgreSQL `EXCLUDE USING gist (loaisan_id WITH =, tsrange(start,end) WITH &&)`** là chốt chặn cuối. Vi phạm constraint được dịch thành `409 BOOKING_TIME_CONFLICT`. | Đạt. Đã kiểm chứng: 6 request song song cho ra đúng 1 thành công |
| Hủy sân | Nhân viên: mọi lúc, theo State. Khách: chỉ đơn của mình, ≥ 2 giờ trước giờ chơi. Hủy xong giải phóng slot (constraint chỉ áp cho trạng thái active). | Đạt + **Đã fix** (kênh khách) |
| Check-in | Nhân viên check-in tại quầy. Khách **tự check-in** trong cửa sổ [−30 phút, +15 phút] quanh giờ bắt đầu. | Đạt + **Đã fix** |
| Idempotency | Header `Idempotency-Key` cho các write quan trọng | Đạt |

---

## 2. Môn An toàn và Bảo mật ứng dụng Web

### 2.1 Authentication

| Tiêu chí | Trước audit | Sau audit |
|---|---|---|
| Hash mật khẩu | BCrypt cost 10 | BCrypt **cost 12** (hash cũ vẫn verify được). Chính sách mật khẩu: 8–72 byte, có chữ và số. |
| JWT access token | HS256, TTL 1h (prod 24h), không có `iss`/`jti` | HS256, **TTL 15 phút**, claim `iss`, `jti`, `nbf`, `typ=access`, `sid` (id phiên = family của refresh token). Decoder kiểm tra chữ ký, `exp`/`nbf`, `iss`, `typ`, và `sid` chưa bị thu hồi. Secret < 32 byte thì không khởi động. |
| Refresh token | Không có | **Đã fix**: token opaque 256-bit, chỉ lưu SHA-256 trong DB, TTL 7 ngày. **Rotation** mỗi lần refresh. **Reuse detection**: dùng lại token cũ thì thu hồi cả family. Có `POST /auth/logout` để thu hồi. **Đã fix**: logout (hoặc reuse) còn ghi `sid` vào danh sách phiên bị thu hồi (Redis `auth:session:revoked:<sid>`, TTL = thời gian sống access token; tắt Redis thì dùng bộ nhớ), nên access token đã cấp bị từ chối ngay, không còn dùng được thêm tối đa 15 phút. Redis lỗi thì fail-open: phiên vẫn chết khi access token hết hạn. |
| Xác thực email | Không có | **Đã fix**: token ngẫu nhiên, hết hạn sau 24h, dùng 1 lần (UPDATE … RETURNING nguyên tử), chỉ lưu hash. Email gửi qua Resend, có nhật ký gửi. Chưa xác thực thì login trả `403 EMAIL_NOT_VERIFIED`. |
| Chống dò tài khoản | Không | Login khách so BCrypt với hash giả khi email không tồn tại (thời gian phản hồi đồng đều). `resend-verification` luôn trả 202. |
| Mật khẩu mặc định | Migration V9 seed `admin/manager/cashier` với mật khẩu **`admin123`** (lỗi nghiêm trọng, A07) | **Đã fix**: `StaffCredentialHardening` xoay mật khẩu từ biến môi trường `STAFF_*_PASSWORD` (≥ 12 ký tự). Tài khoản nào vẫn dùng mật khẩu mặc định thì bị vô hiệu hóa. |
| Khóa tài khoản tạm | Không | **Đã fix**: `LoginAttemptGuard` khóa 15 phút sau 5 lần sai trong 15 phút, tính theo cặp **(tài khoản, IP)**. Trước đây khóa theo tài khoản nên ai cũng khóa được admin bằng 5 lần sai (DoS); giờ chỉ IP dò mật khẩu bị khóa, chủ tài khoản ở IP khác vẫn đăng nhập được. Dò từ nhiều IP vẫn bị chặn bởi rate limit theo IP và BCrypt cost 12. |

### 2.2 Authorization (RBAC và IDOR/BOLA)

| Tiêu chí | Trước audit | Sau audit |
|---|---|---|
| RBAC | ADMIN / QUAN_LY / THU_NGAN theo URL. `anyRequest().authenticated()` nên **mọi token hợp lệ đều vào được các endpoint không liệt kê** | **Đã fix**: thêm vai trò `CUSTOMER`, chỉ vào được `/api/v1/customer/**`. Chuyển sang **deny-by-default**: `anyRequest()` chỉ cho nhân viên. Endpoint quản lý tài khoản khách và nhật ký email chỉ dành cho `ADMIN`. Role lạ trong JWT bị bỏ qua. |
| IDOR/BOLA | Chưa có kênh khách | **Đã fix**: server **bỏ qua** `khachhangId` do khách gửi (chống mass assignment), chủ sở hữu suy ra từ JWT. Trường này còn trong DTO để stack demo bật lại được lỗ hổng. Mọi truy vấn đều có điều kiện `khachhang_id = :owner`. Thao tác trên đơn của người khác trả **404** (không lộ sự tồn tại). Có unit test `CustomerBookingIdorTest` và test E2E. |
| Khoá / hạ quyền ADMIN | API đổi trạng thái và vai trò nhân viên không kiểm tra gì: admin có thể tự khoá mình, hoặc khoá/hạ quyền ADMIN cuối cùng, và khi đó không ai quản lý được nhân viên nữa | **Đã fix (10/12/2026)**: không được đổi trạng thái hay vai trò của **chính tài khoản đang đăng nhập**. Thay đổi làm mất ADMIN đang `ACTIVE` cuối cùng bị từ chối (400 `At least one active ADMIN account is required`). Các dòng ADMIN đang active bị khoá bằng `SELECT … FOR UPDATE` trước khi đếm, nên hai admin hạ quyền nhau cùng lúc thì chỉ một bên thành công (E2E chạy 10 lần đều còn đúng 1 ADMIN). Có unit test trong `AdminManagementApplicationServiceTest`. |
| Webhook thanh toán | So sánh secret bằng `equals` (timing attack), response trả lại secret | **Đã fix**: `MessageDigest.isEqual`, không trả secret trong response webhook |

### 2.3 OWASP Top 10

| Rủi ro | Biện pháp | Trạng thái |
|---|---|---|
| A03 SQL Injection | JPA và `NamedParameterJdbcTemplate` với bind parameter. Đã rà soát: không có câu SQL nối chuỗi từ input người dùng. | Đạt (kiểm thử E2E) |
| A03 XSS | API chỉ trả JSON. Angular tự escape (không dùng `innerHTML` hay `bypassSecurityTrust`). Họ tên bị validate bằng whitelist ký tự. Nội dung email escape bằng `HtmlUtils.htmlEscape`. CSP chặt cho cả API và SPA. | Đạt + **Đã fix** |
| CSRF | API stateless, token đi trong header `Authorization` (không dùng cookie), nên CSRF không khai thác được. CSRF được tắt **có chủ đích**. CORS `allowCredentials=false`. | Đạt (có lập luận) |
| CORS | Whitelist từ `APP_CORS_ALLOWED_ORIGINS=https://badminton.quangvinh.me`, loại bỏ `*` | **Đã fix** |
| Security headers | Không cấu hình | **Đã fix**: HSTS (1 năm, includeSubDomains), CSP (`default-src 'none'` cho API; CSP whitelist cho SPA), `X-Frame-Options: DENY`, `nosniff`, `Referrer-Policy`, `Permissions-Policy`, COOP/CORP, `Cache-Control: no-store` cho API, `server_tokens off` |
| Rate limiting | Không có | **Đã fix**: `RateLimitingFilter` theo IP thật (`CF-Connecting-IP`): login 5/phút, đăng ký 10/15 phút, **gửi lại email 3/15 phút** (chống spam Resend), verify 20/15 phút, toàn API 300/phút. Trả `429` kèm `Retry-After`. Nginx `limit_req` làm lớp chặn DoS thô. |
| A05 Misconfiguration | Prod: Swagger tắt, actuator chỉ mở `health` (không có details), `server.error.include-*=never`, JSON lỗi thống nhất không lộ stacktrace | **Đã fix** |
| A02 Secrets | Toàn bộ secret (DB, Redis, JWT, mật khẩu staff, Resend key, Tunnel token) chỉ nằm trong `deploy/.env` (chmod 600, gitignore) | **Đã fix** |

### 2.4 Hạ tầng triển khai

| Tiêu chí | Hiện thực |
|---|---|
| Không lộ cổng | Nginx chỉ bind `127.0.0.1:3000` và `127.0.0.1:8080`. Postgres, Redis và backend nằm trong mạng Docker nội bộ, không publish cổng. |
| Truy cập công khai | Chỉ qua Cloudflare Tunnel (`cloudflared`, `network_mode: host`, token riêng của chủ domain), tách biệt với tunnel SSH của chủ VPS |
| Firewall | `ufw`: chặn incoming mặc định, mở 22/tcp (giữ quản trị), chặn tường minh 3000/8080/5432/6379 |
| Container | Backend chạy user non-root, giới hạn RAM; Redis có mật khẩu |

---

## 3. Ngoài phạm vi / đề xuất

- Giao diện Angular cho khách tự đặt sân chưa có (API đã sẵn sàng; staff UI vẫn dùng bình thường).
- Rate limiter đang lưu trong bộ nhớ (1 instance). Khi scale ngang nên chuyển sang Redis.
- Gửi email đến địa chỉ bất kỳ cần domain đã xác minh trên Resend. Với sender `onboarding@resend.dev`, Resend chỉ cho gửi tới email chủ tài khoản; trường hợp này được ghi nhận ở `email_notification_logs`.

---

## 4. Kết quả kiểm chứng trên môi trường thật (08/12/2026)

`python deploy/verify_prod.py --env-file deploy/.env --origin-ip <IP VPS>` chạy từ máy local, gọi trực tiếp `https://api-badminton.quangvinh.me` và `https://badminton.quangvinh.me`: **69/69 PASS**.

- Báo cáo chi tiết: `deploy/reports/verify_report_20261208-223753.md` (kèm `.json` và log console `verify_console_20261208-223753.txt`).
- Race condition: 6 request song song đặt cùng sân, cùng giờ, kết quả `[201, 409, 409, 409, 409, 409]`.
- IDOR: khách khác xem, hủy hoặc check-in đơn không phải của mình đều nhận `404`. RBAC: CUSTOMER gọi API ADMIN hoặc API nhân viên nhận `403`.
- Rate limit: login `[401, 401, 429, …]` kèm `Retry-After`; gửi lại email xác thực `[202, 202, 202, 429, 429, 429]`.
- Truy cập trực tiếp IP VPS vào cổng 3000/8080/5432/6379: không kết nối được.
- Email: Observer kích hoạt đủ các sự kiện `VERIFY_EMAIL`, `BOOKING_CREATED`, `BOOKING_CHECKED_IN`, `BOOKING_CANCELLED`. Ở lần chạy này `RESEND_API_KEY` chưa được cấu hình nên trạng thái là `SKIPPED`. Khi điền key vào `deploy/.env` trên VPS và restart backend, trạng thái sẽ là `SENT` (kèm `providerMessageId` của Resend).
- Unit test mới: `LichDatStateTest` (State pattern), `RefreshTokenServiceTest` (rotation, reuse detection), `CustomerBookingIdorTest` (IDOR).

## 5. Sự cố 504 Gateway Timeout (08–09/12/2026)

- **Triệu chứng:** frontend vẫn trả 200, nhưng đăng nhập nhân viên và `/actuator/health` treo 60 giây rồi Nginx trả 504. SSH xác thực xong thì treo.
- **Nguyên nhân:** từ 22:38:32 ngày 08/12, mọi thao tác ghi đĩa trên VPS (VM QEMU) dừng hẳn: journal hệ thống, log Docker của cả 5 container và Postgres đều không ghi thêm. Thao tác chỉ đọc vẫn chạy; thao tác cần ghi hoặc fsync (INSERT/COMMIT, mở phiên SSH) thì bị treo. Đĩa mới dùng 13%. Không phải lỗi port hay cấu hình BE; nhiều khả năng do lưu trữ phía nhà cung cấp VPS.
- **Khắc phục:** chủ VPS reboot máy; stack tự khởi động lại nhờ `restart: unless-stopped`.
- **Phòng ngừa:**
  - Thêm timeout fail-fast trong `application-prod.yml`: Hikari 5s, `statement_timeout` 15s, `idle_in_transaction_session_timeout` 60s, Redis 2s. Khi có sự cố, API trả lỗi ngay thay vì giữ thread tới 504.
  - Xoay vòng log Docker (10 MB × 3 file) để log không làm đầy đĩa.
- **Kiểm chứng lại:** `verify_report_20261209-071720.md` cho kết quả **69/69 PASS**.

## 6. Bổ sung ngày 09/12/2026

**Frontend (lỗ hổng A07, lộ thông tin đăng nhập):**

- Bỏ dòng "Demo: admin, manager, cashier / admin123" trên trang đăng nhập.
- Bỏ mật khẩu mặc định `admin123` khi tạo nhân viên.
- Form nhân viên áp chính sách mật khẩu: 8–72 ký tự, có chữ và số. Khi sửa nhân viên thì không hiển thị và không gửi lại mật khẩu; state UI không lưu mật khẩu.
- Quét 33 file JS của bản production: không còn `admin123`.

**Phiên đăng nhập FE:**

- FE lưu refresh token. Interceptor tự gọi `/auth/refresh` khi access token (15 phút) hết hạn, rồi gửi lại request (nhiều request cùng lúc chỉ refresh 1 lần).
- Đăng xuất gọi `/auth/logout` để thu hồi refresh token và cả access token của phiên đó phía server. Các phiên khác (thiết bị khác) không bị ảnh hưởng.

**Backend:** API tạo nhân viên cũng áp `PasswordPolicy`. Trước đây API này chấp nhận cả `123456`.

**Kiểm thử luồng nghiệp vụ tại quầy** (`deploy/verify_staff_flow.py`): **45/45 PASS** (`deploy/reports/verify_staff_20261209-072434.md`).

- Đăng nhập 3 vai trò; refresh token cho nhân viên.
- 21 API đọc dữ liệu và màn hình quản trị.
- Phân quyền THU_NGAN / QUAN_LY / ADMIN.
- Vòng đời đơn: đặt cọc → đổi lịch → khuyến mãi → check-in → dịch vụ → QR → check-out (tính tiền sân, dịch vụ, giảm giá, trừ cọc); không hủy được đơn đã hoàn thành; hủy kèm hoàn cọc.
- Quản lý nhân viên; API không trả mật khẩu; không endpoint nào chậm hơn 3 giây.

**E2E bảo mật chạy lại:** **69/69 PASS** (`deploy/reports/verify_report_20261209-072549.md`).

**Đăng nhập nhân viên trên production:** mật khẩu của `admin`, `manager`, `cashier` nằm trong `deploy/.env` trên máy quản trị và trên VPS (biến `STAFF_*_PASSWORD`, chmod 600). Không ghi ở bất kỳ đâu trên giao diện hay trong repo.

## 7. Giao diện tự phục vụ cho khách hàng (09/12/2026)

**Frontend `/khach`:** khu vực riêng, phiên đăng nhập tách biệt hoàn toàn với phiên nhân viên.

| Màn hình | Route | Chức năng |
|---|---|---|
| Đăng ký | `/khach/dang-ky` | Validate giống phía server (họ tên chữ cái, SĐT VN, mật khẩu 8–72 ký tự có chữ và số, nhập lại khớp); hướng dẫn kiểm tra email; gửi lại email |
| Xác thực email | `/khach/xac-thuc?token=…` | Link trong email Resend trỏ về đây; token bị xóa khỏi URL và lịch sử ngay sau khi đọc |
| Đăng nhập | `/khach/dang-nhap` | Chưa xác thực email thì báo lỗi kèm nút gửi lại; tự gia hạn phiên bằng refresh token |
| Đặt sân | `/khach/dat-san` | 14 ngày; thời lượng 1/1,5/2 giờ; lưới khung giờ trống theo từng sân (khóa giờ đã qua và giờ trùng lịch); giá tạm tính; xử lý 409 trùng lịch bằng cách tải lại lưới |
| Lịch của tôi | `/khach/lich-cua-toi` | Tab Sắp tới / Lịch sử; tự check-in trong khoảng [−30', +15']; hủy online trước giờ chơi ≥ 2 giờ (kèm lý do) |

**Backend bổ sung:**

- `GET /api/v1/customer/availability?date=` chỉ trả `loaisanId/startTime/endTime` của các khung đã bị giữ, không có thông tin người đặt (kiểm thử "Privacy" PASS).
- Link xác thực email dùng `APP_PUBLIC_FRONTEND_URL`.

**Kiểm thử giao diện:** chạy trên bản sao đầy đủ của stack tại localhost (không nhập thông tin đăng nhập trên production), gồm desktop và mobile 375px. Đã kiểm:

- Đăng ký (validation), đăng nhập khi chưa xác thực (chặn), xác thực bằng link, đăng nhập.
- Đặt 2 sân; lưới giờ cập nhật ngay sau khi đặt.
- Check-in (DA_COC → DANG_CHOI); hủy lịch với lý do chứa `<img onerror>`: hiển thị dạng text, không thực thi (Angular escape).

**Kết quả trên production:** E2E bảo mật **70/70 PASS** (`verify_report_20261209-075532.md`), luồng quầy **45/45 PASS** (`verify_staff_20261209-075706.md`).

## 8. Chuẩn hóa định dạng mã nguồn Java

- Toàn bộ 339 file Java (main + test) được format bằng formatter dòng lệnh của **IntelliJ IDEA 2024.3.5**, theo code style dự án `codestyle/BadmintonHub-IntelliJ.xml`: lề 120, thụt lề 4, tự xuống dòng tham số và chuỗi gọi khi dài.
- Kết quả: số dòng dài hơn 200 ký tự giảm từ 88 xuống 0. Các dòng dài còn lại là chuỗi literal hoặc text block, formatter không tách.
- Sửa lỗi mã hóa có sẵn từ trước trong `KhachHangRequest`: thông báo validate số điện thoại bị vỡ chữ tiếng Việt.
- Toàn bộ unit test pass sau khi format.
- Cách dùng trong IDE: *Settings → Editor → Code Style → ⚙ → Import Scheme → IntelliJ IDEA code style XML*.

## 9. Kích hoạt gửi email thật qua Resend và trang mặc định (09/12/2026)

- Domain gửi `quangvinh.me` đã được verify trên Resend (DKIM `resend._domainkey`, SPF/MX ở `send.quangvinh.me`). Địa chỉ gửi: `BadmintonHub <no-reply@quangvinh.me>`.
- `RESEND_API_KEY` và `NOTIFICATION_EMAIL_FROM` chỉ nằm trong `deploy/.env` (gitignored, chmod 600 trên VPS). Chỉ cần restart backend để nạp, không phải build lại.
- Script E2E đăng ký khách bằng địa chỉ test chính thức của Resend (`delivered+<nhãn>@resend.dev`) thay cho `@example.com`. Email test vẫn đi qua Resend thật nhưng không bị bounce, nên không làm giảm uy tín domain gửi.
- Script kiểm tra thêm: khi có key, log email xác thực phải là `SENT` và có `providerMessageId`.
- **Kết quả:** **72/72 PASS** (`verify_report_20261209-130320.md`). Email xác thực của khách A và B ở trạng thái `SENT`, kèm message id Resend.
- **FE:** trang mặc định (`/`) và mọi đường dẫn không tồn tại đều chuyển về cổng khách hàng `/khach/dang-nhap`. Nhân viên đăng nhập tại `/login`; trang quản trị (ví dụ `/dashboard`) khi chưa đăng nhập vẫn chuyển về `/login`.
- **Sau khi merge `develop` vào `main` và deploy lại từ `main`:** E2E bảo mật **72/72 PASS** (`verify_report_20261209-130856.md`), luồng quầy **45/45 PASS** (`verify_staff_20261209-131051.md`).

## 10. Triển khai đầy đủ Kafka trên VPS (09/12/2026)

Trước đó prod chạy profile nhẹ (`KAFKA_ENABLED=false`, `OUTBOX_RELAY_ENABLED=false`). VPS có 8 GB RAM (toàn stack dùng khoảng 1,2 GB) nên đã bật đầy đủ:

| Thành phần | Cấu hình |
|---|---|
| Kafka | `apache/kafka:4.1.1`, chế độ **KRaft** 1 node (Kafka 4.x đã bỏ Zookeeper), heap tối đa 512 MB, giới hạn container 900 MB, lưu 72 giờ, volume `kafkadata`. Chỉ nằm trong mạng nội bộ Docker, không publish cổng ra host. |
| Producer | `OutboxEventRelay` (scheduled, 5 giây/lần) đọc bảng `outbox_events` trạng thái `PENDING` và gửi lên topic `badmintonhub.lichdat.events`. Ghi outbox nằm cùng transaction với đặt sân (Transactional Outbox) nên Kafka lỗi không làm hỏng đặt sân. |
| Consumer | `LichDatEventKafkaConsumer`, group `badmintonhub-api`, `auto-offset-reset=earliest`, khử trùng lặp thông báo bằng Redis. |
| Thông báo chủ sân | Mới chỉ ghi log. Email và Telegram cho chủ sân chưa bật (cần `NOTIFICATION_EMAIL_TO` / Telegram token). |

**Kết quả trên production:**
- Topic được tạo tự động; 83 sự kiện tồn đọng từ các lần kiểm thử trước được đẩy hết sang Kafka và consumer đọc đủ, **lag = 0**.
- Sau lần chạy E2E mới: 93/93 sự kiện `PUBLISHED`, lag = 0. Bộ E2E vẫn **72/72 PASS** (`verify_report_20261209-132723.md`).
- RAM: Kafka dùng khoảng 420 MB, toàn stack còn trống khoảng 6 GB.

**Lỗi phát hiện và đã sửa:** sau khi backend được tạo lại (do thêm Kafka), Nginx vẫn giữ IP cũ của backend nên API trả 502. Đã sửa cấu hình proxy: `resolver 127.0.0.11 valid=10s` và dùng biến cho `proxy_pass`, để Nginx tự phân giải lại DNS nội bộ Docker. Đã thử tạo lại backend mà không động đến Nginx: API tự hồi phục sau khoảng 25 giây.

## 11. Demo tấn công TRƯỚC / SAU khi vá (10–11/12/2026)

Để chứng minh các biện pháp ở mục 2 chặn được tấn công thật (không chỉ trên lý thuyết), nhóm dựng một stack "trước khi vá" chạy **cùng image** với production nhưng bật lại từng lỗ hổng bằng công tắc `BADMINTONHUB_VULN_DEMO_*`, rồi chạy cùng một script tấn công (`deploy/attack_demo.py`) lên cả hai. Chi tiết: [security-attack-demo.md](security-attack-demo.md).

**Kết quả trên VPS (10/12/2026): 8/8 lỗ hổng khai thác được ở bản TRƯỚC và bị chặn ở bản SAU** (`deploy/reports/attack_demo_20261210-235500.md`).

| # | Lỗ hổng | TRƯỚC | SAU |
|---|---|---|---|
| 1 | Brute-force đăng nhập (A07) | đoán đúng mật khẩu sau 18 lần | `429` từ lần thứ 4 |
| 2 | Lạm dụng khóa tài khoản để DoS (A07) | chủ tài khoản bị khóa (`429`) | chủ tài khoản từ IP khác vẫn vào (`200`) |
| 3 | Access token còn sống sau logout (A07) | token cũ → `200` | token cũ → `401` |
| 4 | IDOR xem/hủy đơn người khác (A01) | `200`, hủy được đơn | `404` |
| 5 | Mass assignment đặt sân dưới tên người khác (A01/A08) | đơn gán cho A | đơn vẫn thuộc B |
| 6 | Token khách gọi API nhân viên (A01) | `200`, lộ SĐT/email | `403` |
| 7 | Mật khẩu mặc định `admin/admin123` (A07) | `200` | `401` |
| 8 | Thiếu header chống clickjacking (A05) | nhúng iframe được | bị chặn |

**Điều chỉnh ngày 11/12:** kịch bản #8 trước đây gộp cả "CORS mọi origin". Phần CORS không cho thấy khác biệt: ở bản TRƯỚC, preflight từ origin lạ bị **Cloudflare Access** trả `403` (trang lỗi Cloudflare) trước khi tới backend. Vì vậy #8 chỉ còn chấm clickjacking; kết quả preflight vẫn in ra để tham khảo. Script cũng được đánh số lại liền 1–8 (báo cáo ngày 10/12 dùng số cũ 1, 2, 3, 5–9).

**Hạn chế còn lại (ghi nhận trung thực):** token phía trình duyệt vẫn lưu trong `localStorage` (giảm thiểu bằng CSP chặt, Angular escape, access token 15 phút, thu hồi phía server); `docker-compose.yml` dùng cho máy dev vẫn publish cổng Postgres/Redis/Kafka (production không publish); rate limiter lưu trong bộ nhớ; chưa có MFA cho nhân viên.


## 12. Bắt buộc cọc khi đặt sân (11/12/2026)

**Vấn đề trước khi sửa:**
- Đặt tại quầy có cọc, nhưng mức tối thiểu 30% chỉ được kiểm ở frontend. Gọi thẳng API vẫn tạo được đơn với tiền cọc 0đ (lỗi điển hình "kiểm tra nghiệp vụ chỉ ở client").
- Khách đặt online được tạo đơn với cọc 0đ nhưng trạng thái lại ghi `DA_COC`. Ai cũng giữ sân miễn phí được rồi bỏ không đến.

**Thiết kế (OOAD):**

| Thành phần | Vai trò |
|---|---|
| `TrangThaiLichDat.CHO_COC` + `ChoCocState` | Trạng thái mới trong State pattern: đơn online giữ chỗ, chờ chuyển khoản cọc. Chỉ được `confirmDeposit()` (→ `DA_COC`) hoặc `cancel()` (→ `DA_HUY`). Check-in, đổi lịch, áp khuyến mãi đều bị từ chối. Vòng đời: `CHO_COC → DA_COC → DANG_CHOI → HOAN_THANH`, hoặc `→ DA_HUY`. |
| `DepositPolicy` (domain) | Quy tắc cọc tối thiểu = 30% tiền sân dự tính (cấu hình `BOOKING_DEPOSIT_PERCENT`). Tiền sân dự tính dùng chính `LichDatPricingCalculator` (Strategy pattern) như lúc trả sân. |
| `LichDatApplicationService` | Quầy: `ensureSatisfiedBy` chặn cọc thấp hơn mức tối thiểu (400). Online: tạo `LichDat.createAwaitingDeposit(...)`, không nhận số tiền từ client. |
| `QuoteDepositUseCase` + `GET /lichdats/deposit-quote`, `GET /customer/deposit-quote` | Báo giá cọc từ backend, để FE hiển thị đúng con số backend sẽ kiểm. |
| `CustomerBookingApplicationService` | Đặt online tạo đơn `CHO_COC` và một payment intent (QR) đúng bằng số tiền cọc tối thiểu. `GET /customer/bookings/{id}/deposit` trả số tiền, mã QR, hạn chót. `POST .../deposit/simulate` (chỉ bật ở môi trường demo) giả lập webhook của ngân hàng. |
| `OnlineDepositExpiryService` + `OnlineDepositExpiryScheduler` | Mỗi phút hủy đơn `CHO_COC` quá 10 phút (`CUSTOMER_DEPOSIT_TIMEOUT`) để nhả khung giờ. Intent còn treo chuyển sang `EXPIRED`. Mỗi đơn chạy trong transaction riêng. |
| Migration `V13` | Thêm `CHO_COC` vào CHECK trạng thái. Ràng buộc `EXCLUDE gist` chống trùng lịch giờ tính cả `CHO_COC`, nên đơn đang chờ cọc vẫn giữ chỗ. Thêm index `(status, created_at)` cho job hết hạn. Thêm trạng thái `EXPIRED` cho intent. |

**Bảo mật:**
- Số tiền cọc do server tính; client không gửi được số tiền cho đơn online.
- Endpoint xem và xác nhận cọc kiểm quyền sở hữu: khách khác nhận 404 (chống IDOR).
- Nút mô phỏng thanh toán tắt được bằng `PAYMENT_MOCK_SIMULATION_ENABLED=false`. Khi nối cổng thanh toán thật, chỉ webhook có chữ ký mới xác nhận được cọc.
- Đơn chưa cọc hủy được bất kỳ lúc nào (chưa thu tiền). Đơn đã cọc vẫn chỉ hủy online được nếu còn ít nhất 2 tiếng trước giờ chơi.

**FE:**
- Khách: thanh tóm tắt hiển thị "Tiền sân dự tính" và "Cọc trước 30%". Nút "Giữ chỗ và cọc" mở bước cọc: số tiền, nội dung chuyển khoản, hạn chót đếm ngược. Màn "Lịch của tôi" có trạng thái "Chờ cọc" với nút "Cọc ngay" và "Hủy lịch".
- Quầy: màn xác nhận lấy mức cọc tối thiểu từ backend. Lịch sân hiển thị đơn chờ cọc bằng ô kẻ sọc viền nét đứt.

**Kiểm thử:**
- Unit test: `LichDatStateTest` (CHO_COC), `DepositPolicyTest`, `LichDatApplicationServiceTest` (chặn cọc thiếu, đơn online, báo giá), `CustomerOnlineDepositTest` (tạo QR, mô phỏng, hết hạn, IDOR, hủy đơn chưa cọc).
- E2E `verify_prod.py` có thêm các mục `Deposit`. `verify_staff_flow.py` có thêm kiểm tra quầy cọc dưới mức tối thiểu phải bị 400.
- **Kết quả trên production (sau khi deploy `908c535`, migration V13 đã apply):** E2E bảo mật **92/92 PASS** (`verify_report_20261211-151646.md`), luồng quầy **48/48 PASS** (`verify_staff_20261211-151844.md`). Job tự hủy được kiểm trên stack local: lùi `created_at` của một đơn `CHO_COC` về 15 phút trước; sau khoảng 36 giây đơn chuyển sang `DA_HUY` ("Quá hạn chuyển khoản cọc") và intent chuyển sang `EXPIRED`.

## 13. Rà soát trước khi nộp (19/12/2026)

Chạy thử nhiều request cùng lúc và gọi thẳng API trên bản local, nhóm tìm ra các lỗi sau và đã sửa:

| Lỗi | Trước | Sau |
|---|---|---|
| Hoàn tiền không giới hạn | Đơn cọc 60.000đ hoàn được 99.000.000đ | 400, tiền hoàn tối đa bằng tiền cọc; audit log ghi số tiền |
| Mất tiền dịch vụ | 10 request thêm dịch vụ cùng lúc, đơn chỉ ghi 10.000đ trên 100.000đ | Đủ 100.000đ nhờ khóa dòng |
| Check-in và hủy cùng lúc | Đơn đang chơi mà vẫn có giao dịch hoàn tiền | Chỉ một thao tác thành công |
| Trả sân bằng giờ bắt đầu | Tiền sân 0đ | 400 |
| Lố trên 1 giờ | Chỉ tính 60 phút | Tính theo từng giờ: lẻ ≤ 15 phút bỏ qua, 16–40 phút tính 30, trên 40 phút tính tròn giờ |
| Điểm VIP | Cộng trùng tiền cọc | Tiền sân + phụ thu + dịch vụ − giảm giá |
| Đổi lịch sang giờ cao điểm | Giữ hệ số giá cũ | Lấy hệ số của giờ mới |
| Mã khuyến mãi | Áp nhiều lần, trừ nhiều lượt | Mỗi đơn một mã |
| Rate limit đăng nhập | Gọi `/auth/%6cogin` thì không bị đếm | So đường dẫn đã giải mã |
| Báo lỗi JSON hỏng | In ví dụ `admin` / `admin123` | Thông báo chung |
| Mật khẩu mặc định lúc khởi động | `admin` / `admin123` vào được khoảng nửa giây sau mỗi lần khởi động | Đổi mật khẩu trước khi mở cổng; dữ liệu mẫu không ghi đè nhân viên đã có |
| Giữ chỗ không cọc | Một khách giữ được 26 khung giờ | Tối đa 3 đơn chờ cọc |
| Tham số, đường dẫn sai | 500 | 400 hoặc 404 |

**Quy tắc hủy:** khách đã cọc rồi hủy online thì mất cọc; màn hình báo trước khi khách xác nhận. Nhân viên hủy tại quầy vẫn hoàn được, tối đa bằng tiền cọc.

**Còn lại:** khóa tài khoản nhân viên thì access token cũ vẫn dùng được tới khi hết hạn (tối đa 15 phút); quầy vẫn tạo được đơn ở quá khứ hoặc ngoài giờ mở cửa; khóa idempotency chưa gắn với người dùng.

# Thông báo cho chủ sân — Free Tier

Mục đích: **báo cho chủ sân biết có đơn đặt sân mới** (và các sự kiện vận hành khác) qua **Telegram** và/hoặc **Email HTML**.

```
Đặt sân → Outbox → Aiven Kafka → Consumer → Telegram + Email (template)
```

---

## Cách lấy TELEGRAM_CHAT_ID (chi tiết)

### Cách A — Chat cá nhân với bot (đơn giản nhất)

1. Mở Telegram, tìm **@BotFather** → `/newbot` → đặt tên bot → copy **token** (dạng `7123456789:AAH...`).
2. Tìm bot vừa tạo (tên bạn đặt) → bấm **Start** → gửi tin nhắn bất kỳ, ví dụ: `xin chao`.
3. Mở trình duyệt, dán URL (thay `<TOKEN>` bằng token thật):

```
https://api.telegram.org/bot<TOKEN>/getUpdates
```

4. Trong JSON trả về, tìm:

```json
"chat": {
  "id": 123456789,
  "first_name": "...",
  "type": "private"
}
```

5. Số `123456789` chính là **TELEGRAM_CHAT_ID** (chat cá nhân luôn là số dương).

**Ví dụ:** Nếu thấy `"id": 987654321` → set `TELEGRAM_CHAT_ID=987654321` trên Render.

---

### Cách B — Nhóm Telegram (nhiều người cùng nhận)

1. Tạo **group** trên Telegram.
2. Thêm bot vào group (tìm tên bot → Add to group).
3. Trong group gửi 1 tin nhắn (ví dụ `/start` hoặc `test`).
4. Gọi lại:

```
https://api.telegram.org/bot<TOKEN>/getUpdates
```

5. Tìm `"chat":{"id":-1001234567890,"title":"...","type":"supergroup"}`  
   → **chat_id nhóm thường là số âm**, ví dụ `-1001234567890`.

6. Set `TELEGRAM_CHAT_ID=-1001234567890` (giữ dấu `-`).

**Lưu ý:** Nếu `getUpdates` trả về `{"ok":true,"result":[]}` (rỗng):
- Gửi lại tin nhắn cho bot/group.
- Hoặc tắt **Privacy mode** của bot: @BotFather → `/mybots` → chọn bot → **Bot Settings** → **Group Privacy** → **Turn off** (nếu dùng group).

---

### Cách C — Dùng bot @userinfobot (không cần getUpdates)

1. Tìm **@userinfobot** trên Telegram.
2. Bấm Start → bot trả về **Id** của bạn.
3. Dùng số đó làm `TELEGRAM_CHAT_ID` (chỉ cho chat cá nhân, không dùng cho group).

---

### Kiểm tra gửi thử bằng trình duyệt

Thay `TOKEN`, `CHAT_ID`, nội dung:

```
https://api.telegram.org/bot<TOKEN>/sendMessage?chat_id=<CHAT_ID>&text=BadmintonHub+test+OK
```

Nếu Telegram nhận tin → cấu hình đúng.

---

## Cấu hình Render

```env
TELEGRAM_NOTIFICATION_ENABLED=true
TELEGRAM_BOT_TOKEN=7123456789:AAHxxxxxxxx
TELEGRAM_CHAT_ID=123456789
```

Redeploy → đặt thử 1 sân → nhận tin dạng:

```
BADMINTONHUB — ĐƠN ĐẶT SÂN MỚI

Mã đơn: BK-...
Sân: COURT-01
Thời gian: 12/06/2026 18:00 - 20:00
Khách hàng: ...
SĐT: ...
Tiền cọc: 66.000 VND
Trạng thái: Đã cọc
```

---

## Email HTML (tùy chọn — Resend free)

Email gửi **cho chủ sân** (`NOTIFICATION_EMAIL_TO`) với template HTML (bảng chi tiết đơn).

```env
EMAIL_NOTIFICATION_ENABLED=true
SMTP_HOST=smtp.resend.com
SMTP_PORT=587
SMTP_USERNAME=resend
SMTP_PASSWORD=re_xxxxxxxx
NOTIFICATION_EMAIL_FROM=onboarding@resend.dev
NOTIFICATION_EMAIL_TO=email-chu-san@gmail.com
```

---

## Stack free tier

| Thành phần | Dịch vụ |
|------------|---------|
| API + Consumer | Render |
| DB + Outbox | Neon |
| Kafka | Aiven |
| Telegram | Bot API (miễn phí) |
| Email | Resend SMTP (~100/ngày) |

---

## Troubleshooting

| Vấn đề | Xử lý |
|--------|--------|
| `getUpdates` rỗng | Gửi tin cho bot trước, gọi lại URL |
| Group không nhận | Tắt Group Privacy trên BotFather |
| `chat not found` | Sai chat_id hoặc chưa Start bot |
| Email không có HTML | Bật `EMAIL_NOTIFICATION_ENABLED=true` |
| Không có tên khách | Đơn không gắn khách hàng → hiển thị "Khách vãng lai" |

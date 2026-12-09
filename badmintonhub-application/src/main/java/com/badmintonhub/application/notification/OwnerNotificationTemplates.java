package com.badmintonhub.application.notification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class OwnerNotificationTemplates {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private OwnerNotificationTemplates() {
    }

    public static String telegramBookingCreated(final OwnerBookingDetails details) {
        return """
                BADMINTONHUB — ĐƠN ĐẶT SÂN MỚI
                
                Mã đơn: %s
                Sân: %s
                Thời gian: %s
                Khách hàng: %s
                SĐT: %s
                Tiền cọc: %s
                Trạng thái: %s
                
                Vui lòng kiểm tra Dashboard để xử lý đơn.
                """.formatted(
                details.bookingCode(),
                details.courtCode(),
                formatTimeRange(details.startTime(), details.endTime()),
                details.customerName(),
                details.customerPhone(),
                formatMoney(details.depositAmount()),
                details.statusLabel()
        ).trim();
    }

    public static String emailSubjectBookingCreated() {
        return "[BadmintonHub] Đơn đặt sân mới";
    }

    public static String emailSubject(final String title) {
        return "[BadmintonHub] " + title;
    }

    public static String emailPlainBookingCreated(final OwnerBookingDetails details) {
        return telegramBookingCreated(details);
    }

    public static String emailHtmlBookingCreated(final OwnerBookingDetails details) {
        return """
                <!DOCTYPE html>
                <html lang="vi">
                <head><meta charset="UTF-8"></head>
                <body style="margin:0;padding:24px;background:#f1f5f9;font-family:Segoe UI,Arial,sans-serif;color:#0f172a;">
                  <div style="max-width:560px;margin:0 auto;background:#ffffff;border-radius:12px;border:1px solid #e2e8f0;overflow:hidden;">
                    <div style="background:#2563eb;color:#ffffff;padding:20px 24px;">
                      <div style="font-size:13px;opacity:0.9;letter-spacing:0.04em;">BADMINTONHUB</div>
                      <h1 style="margin:8px 0 0;font-size:22px;font-weight:700;">Đơn đặt sân mới</h1>
                    </div>
                    <div style="padding:24px;">
                      <p style="margin:0 0 16px;line-height:1.6;">Xin chào chủ sân,</p>
                      <p style="margin:0 0 20px;line-height:1.6;">Hệ thống vừa ghi nhận một đơn đặt sân mới. Chi tiết bên dưới:</p>
                      <table style="width:100%%;border-collapse:collapse;font-size:14px;">
                        %s
                      </table>
                      <p style="margin:24px 0 0;font-size:13px;color:#64748b;line-height:1.5;">
                        Vui lòng đăng nhập Dashboard để xác nhận và xử lý đơn.
                      </p>
                    </div>
                    <div style="padding:16px 24px;background:#f8fafc;border-top:1px solid #e2e8f0;font-size:12px;color:#94a3b8;">
                      Email tự động từ BadmintonHub — không trả lời email này.
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(htmlRows(details));
    }

    public static String emailHtml(final String title, final String body) {
        return """
                <!DOCTYPE html>
                <html lang="vi">
                <head><meta charset="UTF-8"></head>
                <body style="margin:0;padding:24px;background:#f1f5f9;font-family:Segoe UI,Arial,sans-serif;color:#0f172a;">
                  <div style="max-width:560px;margin:0 auto;background:#ffffff;border-radius:12px;border:1px solid #e2e8f0;overflow:hidden;">
                    <div style="background:#2563eb;color:#ffffff;padding:20px 24px;">
                      <div style="font-size:13px;opacity:0.9;">BADMINTONHUB</div>
                      <h1 style="margin:8px 0 0;font-size:22px;font-weight:700;">%s</h1>
                    </div>
                    <div style="padding:24px;">
                      <p style="margin:0;line-height:1.7;white-space:pre-line;">%s</p>
                      <p style="margin:24px 0 0;font-size:13px;color:#64748b;">Vui lòng kiểm tra Dashboard để xử lý.</p>
                    </div>
                    <div style="padding:16px 24px;background:#f8fafc;border-top:1px solid #e2e8f0;font-size:12px;color:#94a3b8;">
                      Email tự động từ BadmintonHub — không trả lời email này.
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(escapeHtml(title), escapeHtml(body));
    }

    public static String telegramGeneric(final String title, final String body) {
        return """
                BADMINTONHUB — %s
                
                %s
                """.formatted(title.toUpperCase(), body).trim();
    }

    public static String emailHtmlGeneric(final String title, final String body) {
        return emailHtml(title, body);
    }

    private static String htmlRows(final OwnerBookingDetails details) {
        return row("Mã đơn", details.bookingCode())
                + row("Sân", details.courtCode())
                + row("Thời gian", formatTimeRange(details.startTime(), details.endTime()))
                + row("Khách hàng", details.customerName())
                + row("Số điện thoại", details.customerPhone())
                + row("Tiền cọc", formatMoney(details.depositAmount()))
                + row("Trạng thái", details.statusLabel());
    }

    private static String row(final String label, final String value) {
        return """
                <tr>
                  <td style="padding:10px 12px;border-bottom:1px solid #e2e8f0;color:#64748b;width:38%%;">%s</td>
                  <td style="padding:10px 12px;border-bottom:1px solid #e2e8f0;font-weight:600;">%s</td>
                </tr>
                """.formatted(escapeHtml(label), escapeHtml(value));
    }

    static String formatTimeRange(final String startTime, final String endTime) {
        final String start = formatInstant(startTime);
        final String end = formatInstant(endTime);
        if (start.isBlank() && end.isBlank()) {
            return "—";
        }
        if (end.isBlank()) {
            return start;
        }
        if (start.isBlank()) {
            return end;
        }
        if (start.length() >= 10 && start.substring(0, 10).equals(end.substring(0, 10))) {
            return start + " - " + end.substring(11);
        }
        return start + " - " + end;
    }

    static String formatInstant(final String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        try {
            return LocalDateTime.parse(raw).format(DISPLAY);
        } catch (DateTimeParseException ignored) {
            return raw.replace('T', ' ');
        }
    }

    static String formatMoney(final String amount) {
        if (amount == null || amount.isBlank()) {
            return "0 VND";
        }
        try {
            final BigDecimal value = new BigDecimal(amount);
            return String.format("%,.0f VND", value).replace(',', '.');
        } catch (NumberFormatException ignored) {
            return amount + " VND";
        }
    }

    private static String escapeHtml(final String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    public record OwnerBookingDetails(
            String bookingCode,
            String courtCode,
            String startTime,
            String endTime,
            String customerName,
            String customerPhone,
            String depositAmount,
            String statusLabel
    ) {
    }
}

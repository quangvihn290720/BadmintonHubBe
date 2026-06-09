package com.badmintonhub.application.notification;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LichDatEventNotificationFormatter {

    private static final Pattern EVENT_TYPE = Pattern.compile("\"eventType\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern LICHDAT_CODE = Pattern.compile("\"lichdatCode\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern LICHDAT_ID = Pattern.compile("\"lichdatId\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern STATUS = Pattern.compile("\"status\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern KHUYENMAI_CODE = Pattern.compile("\"khuyenmaiCode\"\\s*:\\s*\"([^\"]+)\"");

    private LichDatEventNotificationFormatter() {
    }

    public static Optional<NotificationCommand> toTelegramNotification(final String kafkaMessage) {
        if (kafkaMessage == null || kafkaMessage.isBlank()) {
            return Optional.empty();
        }

        final String eventType = firstMatch(EVENT_TYPE, kafkaMessage)
                .orElse("LichDatEvent");
        final String code = firstMatch(LICHDAT_CODE, kafkaMessage).orElse("N/A");
        final String lichdatId = firstMatch(LICHDAT_ID, kafkaMessage).orElse("");
        final String status = firstMatch(STATUS, kafkaMessage).orElse("");

        return switch (eventType) {
            case "LichDatCreated" -> Optional.of(new NotificationCommand(
                    NotificationChannel.TELEGRAM,
                    "✅ Đặt sân mới",
                    """
                    Mã booking: %s
                    Trạng thái: %s
                    """.formatted(code, statusLabel(status)).trim()
            ));
            case "LichDatCheckedInEvent" -> Optional.of(new NotificationCommand(
                    NotificationChannel.TELEGRAM,
                    "🏸 Check-in",
                    "Khách đã nhận sân · Mã: %s".formatted(code)
            ));
            case "LichDatCompletedEvent" -> Optional.of(new NotificationCommand(
                    NotificationChannel.TELEGRAM,
                    "💳 Check-out hoàn tất",
                    "Phiên chơi kết thúc · Mã: %s".formatted(code)
            ));
            case "LichDatCancelledEvent" -> Optional.of(new NotificationCommand(
                    NotificationChannel.TELEGRAM,
                    "🗑️ Hủy lịch",
                    "Lịch đã hủy · Mã: %s".formatted(code)
            ));
            case "LichDatRescheduledEvent" -> Optional.of(new NotificationCommand(
                    NotificationChannel.TELEGRAM,
                    "📅 Đổi lịch",
                    "Lịch đã đổi · Mã: %s".formatted(code)
            ));
            case "KhuyenMaiAppliedEvent" -> Optional.of(new NotificationCommand(
                    NotificationChannel.TELEGRAM,
                    "🎁 Áp mã khuyến mãi",
                    "Mã booking: %s · KM: %s".formatted(code, firstMatch(KHUYENMAI_CODE, kafkaMessage).orElse("N/A"))
            ));
            case "ChiTietDichVuAddedEvent" -> Optional.of(new NotificationCommand(
                    NotificationChannel.TELEGRAM,
                    "🥤 Thêm dịch vụ",
                    "Cập nhật dịch vụ cho lịch %s".formatted(lichdatId.isBlank() ? code : lichdatId)
            ));
            case "ThanhToanCreatedEvent" -> Optional.of(new NotificationCommand(
                    NotificationChannel.TELEGRAM,
                    "💰 Thu tiền",
                    "Giao dịch mới cho lịch %s".formatted(lichdatId.isBlank() ? code : lichdatId)
            ));
            default -> Optional.of(new NotificationCommand(
                    NotificationChannel.TELEGRAM,
                    "📣 Sự kiện lịch đặt",
                    "%s · %s".formatted(eventType, code)
            ));
        };
    }

    private static Optional<String> firstMatch(final Pattern pattern, final String input) {
        final Matcher matcher = pattern.matcher(input);
        if (!matcher.find()) {
            return Optional.empty();
        }
        return Optional.ofNullable(matcher.group(1));
    }

    private static String statusLabel(final String status) {
        return switch (status) {
            case "DA_COC" -> "Đã cọc";
            case "DANG_CHOI" -> "Đang chơi";
            case "HOAN_THANH" -> "Hoàn thành";
            case "DA_HUY" -> "Đã hủy";
            default -> status.isBlank() ? "Mới tạo" : status;
        };
    }
}

package com.badmintonhub.application.notification;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LichDatEventNotificationFormatter {

    private static final Pattern EVENT_TYPE = Pattern.compile("\"eventType\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern LICHDAT_CODE = Pattern.compile("\"lichdatCode\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern LICHDAT_ID = Pattern.compile("\"lichdatId\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern STATUS = Pattern.compile("\"status\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern START_TIME = Pattern.compile("\"startTime\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern END_TIME = Pattern.compile("\"endTime\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern LOAISAN_CODE = Pattern.compile("\"loaisanCode\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern CUSTOMER_NAME = Pattern.compile("\"customerName\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern CUSTOMER_PHONE = Pattern.compile("\"customerPhone\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern DEPOSIT_AMOUNT = Pattern.compile("\"depositAmount\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)");
    private static final Pattern KHUYENMAI_CODE = Pattern.compile("\"khuyenmaiCode\"\\s*:\\s*\"([^\"]+)\"");

    private LichDatEventNotificationFormatter() {
    }

    public static List<NotificationCommand> toNotifications(final String kafkaMessage) {
        return buildContent(kafkaMessage)
                .map(LichDatEventNotificationFormatter::toChannelCommands)
                .orElse(List.of());
    }

    public static Optional<NotificationCommand> toTelegramNotification(final String kafkaMessage) {
        return toNotifications(kafkaMessage).stream()
                .filter(command -> command.channel() == NotificationChannel.TELEGRAM)
                .findFirst();
    }

    private static List<NotificationCommand> toChannelCommands(final NotificationContent content) {
        final List<NotificationCommand> commands = new ArrayList<>(2);
        commands.add(new NotificationCommand(
                NotificationChannel.TELEGRAM,
                content.subject(),
                content.telegramMessage(),
                null
        ));
        commands.add(new NotificationCommand(
                NotificationChannel.EMAIL,
                content.subject(),
                content.plainMessage(),
                content.htmlMessage()
        ));
        return commands;
    }

    private static Optional<NotificationContent> buildContent(final String kafkaMessage) {
        if (kafkaMessage == null || kafkaMessage.isBlank()) {
            return Optional.empty();
        }

        final String eventType = firstMatch(EVENT_TYPE, kafkaMessage).orElse("LichDatEvent");
        final String code = firstMatch(LICHDAT_CODE, kafkaMessage).orElse("N/A");
        final String lichdatId = firstMatch(LICHDAT_ID, kafkaMessage).orElse("");
        final String status = firstMatch(STATUS, kafkaMessage).orElse("");

        return switch (eventType) {
            case "LichDatCreated" -> Optional.of(buildBookingCreatedContent(kafkaMessage, code, status));
            case "LichDatCheckedInEvent" -> Optional.of(genericContent(
                    "Check-in san",
                    "Khach da nhan san",
                    "Ma don: %s".formatted(code)
            ));
            case "LichDatCompletedEvent" -> Optional.of(genericContent(
                    "Check-out hoan tat",
                    "Phien choi ket thuc",
                    "Ma don: %s".formatted(code)
            ));
            case "LichDatCancelledEvent" -> Optional.of(genericContent(
                    "Huy lich dat san",
                    "Don da bi huy",
                    "Ma don: %s".formatted(code)
            ));
            case "LichDatRescheduledEvent" -> Optional.of(genericContent(
                    "Doi lich dat san",
                    "Don da duoc doi lich",
                    """
                    Ma don: %s
                    Thoi gian moi: %s
                    """.formatted(
                            code,
                            OwnerNotificationTemplates.formatTimeRange(
                                    firstMatch(START_TIME, kafkaMessage).orElse(""),
                                    firstMatch(END_TIME, kafkaMessage).orElse("")
                            )
                    ).trim()
            ));
            case "KhuyenMaiAppliedEvent" -> Optional.of(genericContent(
                    "Ap ma khuyen mai",
                    "Don duoc ap khuyen mai",
                    "Ma don: %s · KM: %s".formatted(code, firstMatch(KHUYENMAI_CODE, kafkaMessage).orElse("N/A"))
            ));
            case "ChiTietDichVuAddedEvent" -> Optional.of(genericContent(
                    "Them dich vu",
                    "Don duoc them dich vu",
                    "Ma lich: %s".formatted(lichdatId.isBlank() ? code : lichdatId)
            ));
            case "ThanhToanCreatedEvent" -> Optional.of(genericContent(
                    "Thu tien",
                    "Giao dich thanh toan moi",
                    "Ma lich: %s".formatted(lichdatId.isBlank() ? code : lichdatId)
            ));
            default -> Optional.of(genericContent(
                    "Cap nhat don dat san",
                    eventType,
                    "Ma don: %s".formatted(code)
            ));
        };
    }

    private static NotificationContent buildBookingCreatedContent(
            final String kafkaMessage,
            final String code,
            final String status
    ) {
        final OwnerNotificationTemplates.OwnerBookingDetails details = new OwnerNotificationTemplates.OwnerBookingDetails(
                code,
                firstMatch(LOAISAN_CODE, kafkaMessage).orElse("—"),
                firstMatch(START_TIME, kafkaMessage).orElse(""),
                firstMatch(END_TIME, kafkaMessage).orElse(""),
                firstMatch(CUSTOMER_NAME, kafkaMessage).orElse("Khach vang lai"),
                firstMatch(CUSTOMER_PHONE, kafkaMessage).orElse("—"),
                firstMatch(DEPOSIT_AMOUNT, kafkaMessage).orElse("0"),
                statusLabel(status)
        );
        final String subject = OwnerNotificationTemplates.emailSubjectBookingCreated();
        return new NotificationContent(
                subject,
                OwnerNotificationTemplates.telegramBookingCreated(details),
                OwnerNotificationTemplates.emailPlainBookingCreated(details),
                OwnerNotificationTemplates.emailHtmlBookingCreated(details)
        );
    }

    private static NotificationContent genericContent(final String subject, final String title, final String body) {
        return new NotificationContent(
                "[BadmintonHub] " + subject,
                OwnerNotificationTemplates.telegramGeneric(title, body),
                title + "\n\n" + body,
                OwnerNotificationTemplates.emailHtmlGeneric(title, body)
        );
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

    private record NotificationContent(
            String subject,
            String telegramMessage,
            String plainMessage,
            String htmlMessage
    ) {
    }
}

package com.badmintonhub.application.notification;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LichDatEventNotificationFormatter {

    private static final Pattern EVENT_ID = Pattern.compile("\"eventId\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern EVENT_TYPE = Pattern.compile("\"eventType\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern AGGREGATE_ID = Pattern.compile("\"aggregateId\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern LICHDAT_CODE = Pattern.compile("\"lichdatCode\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern STATUS = Pattern.compile("\"status\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern START_TIME = Pattern.compile("\"startTime\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern END_TIME = Pattern.compile("\"endTime\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern LOAISAN_CODE = Pattern.compile("\"loaisanCode\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern CUSTOMER_NAME = Pattern.compile("\"customerName\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern CUSTOMER_PHONE = Pattern.compile("\"customerPhone\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern DEPOSIT_AMOUNT = Pattern.compile("\"depositAmount\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)");

    private static final Set<String> OWNER_ALERT_EVENT_TYPES = Set.of(
            "LichDatCreated",
            "LichDatCheckedInEvent",
            "LichDatCompletedEvent",
            "LichDatCancelledEvent",
            "LichDatRescheduledEvent"
    );

    private LichDatEventNotificationFormatter() {
    }

    public static boolean shouldNotifyOwner(final String kafkaMessage) {
        if (kafkaMessage == null || kafkaMessage.isBlank()) {
            return false;
        }
        return OWNER_ALERT_EVENT_TYPES.contains(
                firstMatch(EVENT_TYPE, kafkaMessage).orElse("")
        );
    }

    public static String dedupKey(final String kafkaMessage, final NotificationChannel channel) {
        return baseEventKey(kafkaMessage) + ":" + channel.name();
    }

    public static List<NotificationCommand> toNotifications(final String kafkaMessage) {
        return buildContent(kafkaMessage)
                .map(LichDatEventNotificationFormatter::toChannelCommands)
                .orElse(List.of());
    }

    public static List<NotificationCommand> toOwnerNotifications(final String kafkaMessage) {
        return toNotifications(kafkaMessage);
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
        if (!shouldNotifyOwner(kafkaMessage)) {
            return Optional.empty();
        }

        final String eventType = firstMatch(EVENT_TYPE, kafkaMessage).orElse("LichDatEvent");
        final String code = firstMatch(LICHDAT_CODE, kafkaMessage).orElse("N/A");
        final String status = firstMatch(STATUS, kafkaMessage).orElse("");

        return switch (eventType) {
            case "LichDatCreated" -> Optional.of(buildBookingCreatedContent(kafkaMessage, code, status));
            case "LichDatCheckedInEvent" -> Optional.of(genericContent(
                    "Check-in",
                    "Khách đã nhận sân",
                    "Mã đơn: %s".formatted(code)
            ));
            case "LichDatCompletedEvent" -> Optional.of(genericContent(
                    "Check-out hoàn tất",
                    "Phiên chơi kết thúc",
                    "Mã đơn: %s".formatted(code)
            ));
            case "LichDatCancelledEvent" -> Optional.of(genericContent(
                    "Hủy lịch",
                    "Đơn đặt sân đã bị hủy",
                    "Mã đơn: %s".formatted(code)
            ));
            case "LichDatRescheduledEvent" -> Optional.of(genericContent(
                    "Đổi lịch",
                    "Đơn đặt sân đã được đổi lịch",
                    """
                            Mã đơn: %s
                            Thời gian mới: %s
                            """.formatted(
                            code,
                            OwnerNotificationTemplates.formatTimeRange(
                                    firstMatch(START_TIME, kafkaMessage).orElse(""),
                                    firstMatch(END_TIME, kafkaMessage).orElse("")
                            )
                    ).trim()
            ));
            default -> Optional.empty();
        };
    }

    private static String baseEventKey(final String kafkaMessage) {
        final Optional<String> eventId = firstMatch(EVENT_ID, kafkaMessage);
        if (eventId.isPresent()) {
            return eventId.get();
        }
        final String eventType = firstMatch(EVENT_TYPE, kafkaMessage).orElse("unknown");
        final String aggregateId = firstMatch(AGGREGATE_ID, kafkaMessage).orElse("unknown");
        return eventType + ":" + aggregateId;
    }

    private static NotificationContent buildBookingCreatedContent(
            final String kafkaMessage,
            final String code,
            final String status
    ) {
        final OwnerNotificationTemplates.OwnerBookingDetails details =
                new OwnerNotificationTemplates.OwnerBookingDetails(
                        code,
                        firstMatch(LOAISAN_CODE, kafkaMessage).orElse("—"),
                        firstMatch(START_TIME, kafkaMessage).orElse(""),
                        firstMatch(END_TIME, kafkaMessage).orElse(""),
                        firstMatch(CUSTOMER_NAME, kafkaMessage).orElse("Khách vãng lai"),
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
                OwnerNotificationTemplates.emailSubject(subject),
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
            case "CHO_COC" -> "Chờ cọc";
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

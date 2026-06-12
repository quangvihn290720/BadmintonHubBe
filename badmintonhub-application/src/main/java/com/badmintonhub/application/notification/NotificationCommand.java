package com.badmintonhub.application.notification;

public record NotificationCommand(
        NotificationChannel channel,
        String subject,
        String message,
        String htmlMessage
) {
    public NotificationCommand(final NotificationChannel channel, final String subject, final String message) {
        this(channel, subject, message, null);
    }
}

package com.badmintonhub.application.notification;

public record NotificationCommand(NotificationChannel channel, String subject, String message) {
}

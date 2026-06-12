package com.badmintonhub.application.notification;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class OwnerNotificationTemplatesTest {

    @Test
    void formatsMoneyAndTimeRange() {
        final var details = new OwnerNotificationTemplates.OwnerBookingDetails(
                "BK-001",
                "COURT-01",
                "2026-06-12T18:00:00",
                "2026-06-12T20:00:00",
                "Nguyen Van An",
                "0901234567",
                "66000",
                "Đã cọc"
        );

        final String telegram = OwnerNotificationTemplates.telegramBookingCreated(details);
        final String html = OwnerNotificationTemplates.emailHtmlBookingCreated(details);

        assertTrue(telegram.contains("12/06/2026 18:00"));
        assertTrue(telegram.contains("66.000 VND"));
        assertTrue(html.contains("<table"));
        assertTrue(html.contains("COURT-01"));
    }
}

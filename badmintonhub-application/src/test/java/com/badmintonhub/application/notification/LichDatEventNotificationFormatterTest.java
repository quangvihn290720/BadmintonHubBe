package com.badmintonhub.application.notification;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LichDatEventNotificationFormatterTest {

    @Test
    void formatsLichDatCreatedEnvelopeForOwner() {
        final String message = """
                {"eventType":"LichDatCreated","aggregateType":"LichDat","aggregateId":"111","payload":{"lichdatId":"111","lichdatCode":"BK-001","status":"DA_COC","startTime":"2026-06-12T18:00:00","endTime":"2026-06-12T20:00:00","depositAmount":66000,"loaisanCode":"COURT-01","customerName":"Nguyen Van An","customerPhone":"0901234567"}}
                """;

        final NotificationCommand telegram = LichDatEventNotificationFormatter.toTelegramNotification(message).orElseThrow();

        assertEquals("[BadmintonHub] Đơn đặt sân mới", telegram.subject());
        assertTrue(telegram.message().contains("BK-001"));
        assertTrue(telegram.message().contains("COURT-01"));
        assertTrue(telegram.message().contains("Nguyen Van An"));
        assertTrue(telegram.message().contains("0901234567"));
        assertTrue(telegram.message().contains("Đã cọc"));
    }

    @Test
    void toNotificationsReturnsTelegramAndHtmlEmail() {
        final String message = """
                {"eventType":"LichDatCreated","aggregateType":"LichDat","aggregateId":"111","payload":{"lichdatId":"111","lichdatCode":"BK-001","status":"DA_COC","startTime":"2026-06-12T18:00:00","endTime":"2026-06-12T20:00:00","depositAmount":66000,"loaisanCode":"COURT-01","customerName":"Nguyen Van An","customerPhone":"0901234567"}}
                """;

        final var commands = LichDatEventNotificationFormatter.toNotifications(message);

        assertEquals(2, commands.size());
        assertEquals(NotificationChannel.TELEGRAM, commands.get(0).channel());
        assertEquals(NotificationChannel.EMAIL, commands.get(1).channel());
        assertNotNull(commands.get(1).htmlMessage());
        assertTrue(commands.get(1).htmlMessage().contains("Đơn đặt sân mới"));
        assertTrue(commands.get(1).htmlMessage().contains("BK-001"));
    }
}

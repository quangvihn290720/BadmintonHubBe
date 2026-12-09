package com.badmintonhub.application.notification;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LichDatEventNotificationFormatterTest {

    private static final String BOOKING_MESSAGE = """
            {"eventId":"e1","eventType":"LichDatCreated","aggregateType":"LichDat","aggregateId":"111","payload":{"lichdatId":"111","lichdatCode":"BK-001","status":"DA_COC","startTime":"2026-06-12T18:00:00","endTime":"2026-06-12T20:00:00","depositAmount":66000,"loaisanCode":"COURT-01","customerName":"Nguyen Van An","customerPhone":"0901234567"}}
            """;

    @Test
    void formatsLichDatCreatedEnvelopeForOwner() {
        final NotificationCommand telegram =
                LichDatEventNotificationFormatter.toTelegramNotification(BOOKING_MESSAGE).orElseThrow();

        assertEquals("[BadmintonHub] Đơn đặt sân mới", telegram.subject());
        assertTrue(telegram.message().contains("BK-001"));
        assertTrue(telegram.message().contains("COURT-01"));
        assertTrue(telegram.message().contains("Nguyen Van An"));
        assertTrue(telegram.message().contains("0901234567"));
        assertTrue(telegram.message().contains("Đã cọc"));
    }

    @Test
    void toNotificationsReturnsTelegramAndHtmlEmail() {
        final var commands = LichDatEventNotificationFormatter.toNotifications(BOOKING_MESSAGE);

        assertEquals(2, commands.size());
        assertEquals(NotificationChannel.TELEGRAM, commands.get(0).channel());
        assertEquals(NotificationChannel.EMAIL, commands.get(1).channel());
        assertNotNull(commands.get(1).htmlMessage());
        assertTrue(commands.get(1).htmlMessage().contains("Đơn đặt sân mới"));
        assertTrue(commands.get(1).htmlMessage().contains("BK-001"));
        assertEquals("e1:TELEGRAM",
                LichDatEventNotificationFormatter.dedupKey(BOOKING_MESSAGE, NotificationChannel.TELEGRAM));
        assertEquals("e1:EMAIL",
                LichDatEventNotificationFormatter.dedupKey(BOOKING_MESSAGE, NotificationChannel.EMAIL));
    }

    @Test
    void skipsThanhToanCreated() {
        final String message = """
                {"eventId":"e2","eventType":"ThanhToanCreatedEvent","aggregateType":"ThanhToan","aggregateId":"222","payload":{"lichdatId":"111"}}
                """;

        assertFalse(LichDatEventNotificationFormatter.shouldNotifyOwner(message));
        assertTrue(LichDatEventNotificationFormatter.toNotifications(message).isEmpty());
    }
}

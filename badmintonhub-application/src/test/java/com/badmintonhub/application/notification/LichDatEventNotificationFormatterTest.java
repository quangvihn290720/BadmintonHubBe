package com.badmintonhub.application.notification;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LichDatEventNotificationFormatterTest {

    @Test
    void formatsLichDatCreatedEnvelope() {
        final String message = """
                {"eventType":"LichDatCreated","aggregateType":"LichDat","aggregateId":"111","payload":{"lichdatId":"111","lichdatCode":"BK-001","status":"DA_COC"}}
                """;

        final NotificationCommand command = LichDatEventNotificationFormatter.toTelegramNotification(message).orElseThrow();

        assertEquals("✅ Đặt sân mới", command.subject());
        assertTrue(command.message().contains("BK-001"));
        assertTrue(command.message().contains("Đã cọc"));
    }
}

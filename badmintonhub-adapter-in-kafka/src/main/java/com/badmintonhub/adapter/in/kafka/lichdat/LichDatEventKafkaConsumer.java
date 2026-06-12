package com.badmintonhub.adapter.in.kafka.lichdat;

import com.badmintonhub.application.notification.LichDatEventNotificationFormatter;
import com.badmintonhub.application.notification.NotificationCommand;
import com.badmintonhub.application.notification.port.out.NotificationPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "badmintonhub.kafka", name = "enabled", havingValue = "true", matchIfMissing = true)
class LichDatEventKafkaConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(LichDatEventKafkaConsumer.class);

    private final NotificationPort notificationPort;

    LichDatEventKafkaConsumer(final NotificationPort notificationPort) {
        this.notificationPort = notificationPort;
    }

    @KafkaListener(topics = "${badmintonhub.kafka.lichdat-events-topic:badmintonhub.lichdat.events}")
    void onLichDatEvent(final String payload) {
        LOGGER.info("Received lichdat event: {}", payload);
        for (final NotificationCommand command : LichDatEventNotificationFormatter.toNotifications(payload)) {
            try {
                notificationPort.send(command);
            } catch (RuntimeException exception) {
                LOGGER.error(
                        "Notification failed on channel {} for '{}': {}",
                        command.channel(),
                        command.subject(),
                        exception.getMessage()
                );
            }
        }
    }
}

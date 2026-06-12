package com.badmintonhub.adapter.in.kafka.lichdat;

import com.badmintonhub.application.notification.LichDatEventNotificationFormatter;
import com.badmintonhub.application.notification.NotificationCommand;
import com.badmintonhub.application.notification.port.out.NotificationDedupPort;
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
    private final NotificationDedupPort notificationDedupPort;

    LichDatEventKafkaConsumer(
            final NotificationPort notificationPort,
            final NotificationDedupPort notificationDedupPort
    ) {
        this.notificationPort = notificationPort;
        this.notificationDedupPort = notificationDedupPort;
    }

    @KafkaListener(topics = "${badmintonhub.kafka.lichdat-events-topic:badmintonhub.lichdat.events}")
    void onLichDatEvent(final String payload) {
        if (!LichDatEventNotificationFormatter.shouldNotifyOwner(payload)) {
            LOGGER.debug("Skip non-owner alert event");
            return;
        }

        LOGGER.info("Received lichdat event: {}", payload);

        for (final NotificationCommand command : LichDatEventNotificationFormatter.toNotifications(payload)) {
            final String dedupKey = LichDatEventNotificationFormatter.dedupKey(payload, command.channel());
            if (!notificationDedupPort.tryAcquire(dedupKey)) {
                LOGGER.info("Skip duplicate {} notification (dedupKey={})", command.channel(), dedupKey);
                continue;
            }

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

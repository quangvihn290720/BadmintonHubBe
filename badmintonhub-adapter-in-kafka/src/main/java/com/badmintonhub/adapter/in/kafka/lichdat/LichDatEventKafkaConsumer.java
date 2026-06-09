package com.badmintonhub.adapter.in.kafka.lichdat;

import com.badmintonhub.application.notification.NotificationChannel;
import com.badmintonhub.application.notification.NotificationCommand;
import com.badmintonhub.application.notification.port.out.NotificationPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Profile("prod-managed")
@ConditionalOnProperty(prefix = "badmintonhub.kafka", name = "enabled", havingValue = "true")
class LichDatEventKafkaConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(LichDatEventKafkaConsumer.class);

    private final NotificationPort notificationPort;

    LichDatEventKafkaConsumer(final NotificationPort notificationPort) {
        this.notificationPort = notificationPort;
    }

    @KafkaListener(topics = "${badmintonhub.kafka.lichdat-events-topic:badmintonhub.lichdat.events}")
    void onLichDatEvent(final String payload) {
        LOGGER.info("Received lichdat event: {}", payload);
        notificationPort.send(new NotificationCommand(NotificationChannel.TELEGRAM, "LichDat event received", payload));
    }
}

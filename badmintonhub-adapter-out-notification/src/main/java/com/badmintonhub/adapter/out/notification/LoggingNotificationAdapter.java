package com.badmintonhub.adapter.out.notification;

import com.badmintonhub.application.notification.NotificationCommand;
import com.badmintonhub.application.notification.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingNotificationAdapter {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingNotificationAdapter.class);

    public void send(final NotificationCommand command) {
        LOGGER.info("[notification:{}] {} - {}", command.channel(), command.subject(), command.message());
    }

    public boolean supports(final NotificationCommand command) {
        return true;
    }
}

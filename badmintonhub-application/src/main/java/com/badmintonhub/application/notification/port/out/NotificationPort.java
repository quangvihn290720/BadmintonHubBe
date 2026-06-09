package com.badmintonhub.application.notification.port.out;

import com.badmintonhub.application.notification.NotificationCommand;

@FunctionalInterface
public interface NotificationPort {

    void send(NotificationCommand command);
}

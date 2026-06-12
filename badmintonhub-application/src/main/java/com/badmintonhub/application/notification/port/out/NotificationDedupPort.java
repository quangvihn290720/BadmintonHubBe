package com.badmintonhub.application.notification.port.out;

public interface NotificationDedupPort {

    /**
     * @return true if this notification was not sent before (and is now recorded)
     */
    boolean tryAcquire(String dedupKey);
}

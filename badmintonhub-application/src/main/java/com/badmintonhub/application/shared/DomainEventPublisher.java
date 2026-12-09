package com.badmintonhub.application.shared;

/**
 * Observer pattern (Subject): tầng application phát sự kiện nghiệp vụ, các Observer (gửi email Resend, ghi log, ...)
 * đăng ký ở tầng adapter mà application không cần biết.
 */
@FunctionalInterface
public interface DomainEventPublisher {

    void publish(Object event);

    static DomainEventPublisher noop() {
        return event -> {
        };
    }
}

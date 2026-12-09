package com.badmintonhub.application.customer.event;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Sự kiện: đơn đặt sân của khách thay đổi (tạo / hủy / check-in) -> gửi email xác nhận.
 */
public record CustomerBookingNotification(Type type, UUID accountId, String email, String fullName, UUID lichdatId,
                                          String lichdatCode, LocalDateTime startTime, LocalDateTime endTime) {

    public enum Type {
        CREATED,
        CANCELLED,
        CHECKED_IN
    }
}

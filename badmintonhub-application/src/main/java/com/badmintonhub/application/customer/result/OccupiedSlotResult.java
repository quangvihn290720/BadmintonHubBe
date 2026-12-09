package com.badmintonhub.application.customer.result;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Khung giờ đã bị chiếm trên một sân: không chứa bất kỳ thông tin nào về người đặt.
 */
public record OccupiedSlotResult(UUID loaisanId, LocalDateTime startTime, LocalDateTime endTime) {
}

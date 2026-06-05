package com.badmintonhub.application.query.result;

import java.time.LocalDateTime;
import java.util.UUID;

public record ScheduleBookingResult(UUID bookingId, String bookingCode, UUID courtId, String courtCode,
                                    LocalDateTime startTime, LocalDateTime endTime, String status) {
}

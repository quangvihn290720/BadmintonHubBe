package com.badmintonhub.domain.shared;

import java.time.LocalDateTime;

public record TimeRange(LocalDateTime startTime, LocalDateTime endTime) {

    public TimeRange {
        if (startTime == null || endTime == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Time range must not be null");
        }

        if (!startTime.isBefore(endTime)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Start time must be before end time");
        }
    }

    public boolean overlaps(final TimeRange other) {
        return startTime.isBefore(other.endTime) && other.startTime.isBefore(endTime);
    }
}

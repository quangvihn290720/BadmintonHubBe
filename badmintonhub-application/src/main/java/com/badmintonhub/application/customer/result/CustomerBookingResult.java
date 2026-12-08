package com.badmintonhub.application.customer.result;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record CustomerBookingResult(UUID lichdatId, String lichdatCode, UUID loaisanId, String loaisanCode,
                                    LocalDateTime startTime, LocalDateTime endTime, String status,
                                    BigDecimal depositAmount, BigDecimal finalAmount, String cancelledReason) {
}

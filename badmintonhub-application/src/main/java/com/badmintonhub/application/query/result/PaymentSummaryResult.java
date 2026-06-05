package com.badmintonhub.application.query.result;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PaymentSummaryResult(UUID id, String type, String method, BigDecimal amount, String status,
                                   LocalDateTime paidAt) {
}

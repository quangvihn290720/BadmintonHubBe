package com.badmintonhub.application.query.result;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ThanhToanSummaryResult(UUID id, String type, String method, BigDecimal amount, String status,
                                     LocalDateTime paidAt) {
}


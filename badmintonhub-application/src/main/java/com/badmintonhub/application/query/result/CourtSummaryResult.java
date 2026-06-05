package com.badmintonhub.application.query.result;

import java.math.BigDecimal;
import java.util.UUID;

public record CourtSummaryResult(UUID id, String code, BigDecimal basePricePerHour, String locationNote, String status) {
}

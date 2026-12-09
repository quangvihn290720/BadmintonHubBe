package com.badmintonhub.application.query.result;

import java.math.BigDecimal;
import java.util.UUID;

public record LoaiSanSummaryResult(UUID id, String code, BigDecimal basePricePerHour, String locationNote,
                                   String status) {
}


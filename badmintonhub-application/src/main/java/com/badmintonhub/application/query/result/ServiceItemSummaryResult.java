package com.badmintonhub.application.query.result;

import java.math.BigDecimal;
import java.util.UUID;

public record ServiceItemSummaryResult(UUID id, String name, String type, BigDecimal price, int stockQuantity, String status) {
}

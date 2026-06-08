package com.badmintonhub.application.query.result;

import java.math.BigDecimal;
import java.util.UUID;

public record ChiTietDichVuSummaryResult(UUID dichVuId, String name, int quantity, BigDecimal unitPrice,
                                              BigDecimal lineTotal) {
}


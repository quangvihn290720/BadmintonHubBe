package com.badmintonhub.application.admin.result;

import java.math.BigDecimal;
import java.util.UUID;

public record AdminLoaiSanResult(UUID id, String code, BigDecimal basePricePerHour, String locationNote,
                                 String status) {
}


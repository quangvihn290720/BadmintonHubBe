package com.badmintonhub.application.admin.result;

import java.math.BigDecimal;
import java.util.UUID;

public record AdminCourtResult(UUID id, String code, BigDecimal basePricePerHour, String locationNote, String status) {
}

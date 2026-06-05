package com.badmintonhub.application.query.result;

import java.math.BigDecimal;
import java.util.UUID;

public record BookingServiceItemSummaryResult(UUID serviceItemId, String name, int quantity, BigDecimal unitPrice,
                                              BigDecimal lineTotal) {
}

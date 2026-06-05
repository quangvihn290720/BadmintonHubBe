package com.badmintonhub.application.admin.result;

import java.math.BigDecimal;
import java.util.UUID;

public record AdminServiceItemResult(UUID id, String name, String type, BigDecimal price, int stockQuantity,
                                     String status) {
}

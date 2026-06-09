package com.badmintonhub.adapter.in.web.admin;

import jakarta.validation.constraints.NotBlank;

record StockAdjustmentRequest(int adjustment, @NotBlank String reason) {
}

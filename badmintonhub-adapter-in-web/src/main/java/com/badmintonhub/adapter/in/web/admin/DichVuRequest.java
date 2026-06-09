package com.badmintonhub.adapter.in.web.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

record DichVuRequest(@NotBlank String name, @NotBlank String type, @NotNull BigDecimal price, int stockQuantity,
                     @NotBlank String status) {
}

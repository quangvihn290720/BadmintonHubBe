package com.badmintonhub.adapter.in.web.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

record LoaiSanRequest(@NotBlank String code, @NotNull BigDecimal basePricePerHour, String locationNote,
                      @NotBlank String status) {
}

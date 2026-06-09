package com.badmintonhub.adapter.in.web.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

record KhuyenMaiRequest(@NotBlank String code, @NotBlank String loaiGiamGia, @NotNull BigDecimal discountValue,
                        int remainingQuantity, @NotNull LocalDateTime expiredAt, @NotBlank String status) {
}

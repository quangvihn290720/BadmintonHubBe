package com.badmintonhub.adapter.in.web.lichdat;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record CreateLichDatRequest(UUID khachhangId, @NotNull UUID nhanvienId, @NotNull UUID loaisanId,
                                   @NotNull LocalDateTime startTime, @NotNull LocalDateTime endTime,
                                   @DecimalMin(value = "0.00") BigDecimal depositAmount, String depositPhuongThuc,
                                   String depositTransactionCode) {
}



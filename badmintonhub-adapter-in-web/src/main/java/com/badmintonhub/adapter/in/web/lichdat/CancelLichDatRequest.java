package com.badmintonhub.adapter.in.web.lichdat;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record CancelLichDatRequest(@NotBlank String reason, @DecimalMin("0.00") BigDecimal refundAmount,
                                   String refundPhuongThuc, String transactionCode) {
}



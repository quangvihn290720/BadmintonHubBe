package com.badmintonhub.adapter.in.web.lichdat;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddChiTietDichVuRequest(
        @NotNull UUID dichVuId,
        @Min(1) int quantity,
        String note
) {
}


package com.badmintonhub.adapter.in.web.lichdat;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddChiTietDichVuRequest(@NotNull @JsonAlias("serviceItemId") UUID dichVuId, @Min(1) int quantity,
                                      String note) {
}

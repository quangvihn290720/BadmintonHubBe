package com.badmintonhub.adapter.in.web.booking;

import jakarta.validation.constraints.NotBlank;

public record ApplyPromotionRequest(@NotBlank String promotionCode) {
}

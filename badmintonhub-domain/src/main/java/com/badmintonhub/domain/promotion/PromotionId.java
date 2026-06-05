package com.badmintonhub.domain.promotion;

import java.util.UUID;

public record PromotionId(UUID value) {
    public PromotionId {
        if (value == null) {
            throw new IllegalArgumentException("Promotion id must not be null");
        }
    }
}

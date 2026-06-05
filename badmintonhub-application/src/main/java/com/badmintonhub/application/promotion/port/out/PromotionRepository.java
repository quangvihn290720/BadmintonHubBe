package com.badmintonhub.application.promotion.port.out;

import com.badmintonhub.domain.promotion.Promotion;
import com.badmintonhub.domain.promotion.PromotionId;

import java.util.Optional;

public interface PromotionRepository {
    Optional<Promotion> findByCode(String code);

    boolean consumeIfAvailable(PromotionId promotionId);
}

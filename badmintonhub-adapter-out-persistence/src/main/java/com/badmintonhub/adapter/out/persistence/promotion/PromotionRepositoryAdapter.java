package com.badmintonhub.adapter.out.persistence.promotion;

import com.badmintonhub.application.promotion.port.out.PromotionRepository;
import com.badmintonhub.domain.promotion.Promotion;
import com.badmintonhub.domain.promotion.PromotionId;
import com.badmintonhub.domain.shared.Money;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
class PromotionRepositoryAdapter implements PromotionRepository {

    private final PromotionJpaRepository repository;

    PromotionRepositoryAdapter(final PromotionJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Promotion> findByCode(final String code) {
        return repository.findByCode(code).map(entity -> new Promotion(
                new PromotionId(entity.getId()),
                entity.getCode(),
                entity.getDiscountType(),
                Money.of(entity.getDiscountValue()),
                entity.getRemainingQuantity(),
                entity.getExpiredAt(),
                entity.getStatus()
        ));
    }

    @Override
    @Transactional
    public boolean consumeIfAvailable(final PromotionId promotionId) {
        return repository.consumeIfAvailable(promotionId.value()) == 1;
    }
}

package com.badmintonhub.adapter.out.persistence.promotion;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

interface PromotionJpaRepository extends JpaRepository<PromotionJpaEntity, UUID> {

    Optional<PromotionJpaEntity> findByCode(String code);

    @Modifying
    @Query("""
            update PromotionJpaEntity promotion
            set promotion.remainingQuantity = promotion.remainingQuantity - 1
            where promotion.id = :id
              and promotion.status = com.badmintonhub.domain.promotion.PromotionStatus.ACTIVE
              and promotion.expiredAt > current_timestamp
              and promotion.remainingQuantity > 0
            """)
    int consumeIfAvailable(@Param("id") UUID id);
}

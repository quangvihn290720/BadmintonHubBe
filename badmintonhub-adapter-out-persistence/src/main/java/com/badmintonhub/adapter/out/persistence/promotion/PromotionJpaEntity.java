package com.badmintonhub.adapter.out.persistence.promotion;

import com.badmintonhub.domain.promotion.DiscountType;
import com.badmintonhub.domain.promotion.PromotionStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "promotions")
class PromotionJpaEntity {

    @Id
    private UUID id;
    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;
    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 30)
    private DiscountType discountType;
    @Column(name = "discount_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountValue;
    @Column(name = "remaining_quantity", nullable = false)
    private int remainingQuantity;
    @Column(name = "expired_at", nullable = false)
    private LocalDateTime expiredAt;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PromotionStatus status;

    UUID getId() { return id; }
    String getCode() { return code; }
    DiscountType getDiscountType() { return discountType; }
    BigDecimal getDiscountValue() { return discountValue; }
    int getRemainingQuantity() { return remainingQuantity; }
    LocalDateTime getExpiredAt() { return expiredAt; }
    PromotionStatus getStatus() { return status; }
}

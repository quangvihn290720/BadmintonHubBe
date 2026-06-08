package com.badmintonhub.domain.khuyenmai;

import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public record KhuyenMai(
        KhuyenMaiId id,
        String code,
        LoaiGiamGia loaiGiamGia,
        Money discountValue,
        int remainingQuantity,
        LocalDateTime expiredAt,
        TrangThaiKhuyenMai status
) {
    public KhuyenMai {
        Objects.requireNonNull(id);
        if (code == null || code.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "KhuyenMai code must not be blank");
        }
        Objects.requireNonNull(loaiGiamGia);
        Objects.requireNonNull(discountValue);
        Objects.requireNonNull(expiredAt);
        Objects.requireNonNull(status);
        if (remainingQuantity < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Remaining quantity must not be negative");
        }
    }

    public boolean isAvailable(final LocalDateTime now) {
        return status == TrangThaiKhuyenMai.ACTIVE && expiredAt.isAfter(now) && remainingQuantity > 0;
    }

    public Money calculateDiscount(final Money payableAmount) {
        return switch (loaiGiamGia) {
            case FIXED_AMOUNT -> discountValue.amount().compareTo(payableAmount.amount()) > 0
                    ? payableAmount
                    : discountValue;
            case PERCENT -> {
                final BigDecimal percentage = discountValue.amount().min(BigDecimal.valueOf(100));
                yield payableAmount.multiply(percentage.divide(BigDecimal.valueOf(100)));
            }
        };
    }
}



package com.badmintonhub.domain.dichvu;

import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;

import java.util.Objects;

public record DichVu(
        DichVuId id,
        String name,
        LoaiDichVu type,
        Money price,
        int stockQuantity,
        TrangThaiDichVu status
) {

    public DichVu {
        Objects.requireNonNull(id);
        if (name == null || name.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Service item name must not be blank");
        }
        Objects.requireNonNull(type);
        Objects.requireNonNull(price);
        if (stockQuantity < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Stock quantity must not be negative");
        }
        Objects.requireNonNull(status);
    }
}



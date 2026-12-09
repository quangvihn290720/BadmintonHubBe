package com.badmintonhub.adapter.out.persistence.lichdat;

import com.badmintonhub.application.loaisan.port.out.LoaiSanPricingPort;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import org.springframework.stereotype.Repository;

@Repository
class LoaiSanPricingAdapter implements LoaiSanPricingPort {

    private final LoaiSanJpaRepository repository;

    LoaiSanPricingAdapter(final LoaiSanJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Money basePricePerHour(final LoaiSanId loaisanId) {
        return repository.findById(loaisanId.value())
                .map(entity -> Money.of(entity.getBasePricePerHour()))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "LoaiSan not found"));
    }
}


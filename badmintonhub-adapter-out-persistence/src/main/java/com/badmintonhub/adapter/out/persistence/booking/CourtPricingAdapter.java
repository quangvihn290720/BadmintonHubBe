package com.badmintonhub.adapter.out.persistence.booking;

import com.badmintonhub.application.court.port.out.CourtPricingPort;
import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import org.springframework.stereotype.Repository;

@Repository
class CourtPricingAdapter implements CourtPricingPort {

    private final CourtJpaRepository repository;

    CourtPricingAdapter(final CourtJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Money basePricePerHour(final CourtId courtId) {
        return repository.findById(courtId.value())
                .map(entity -> Money.of(entity.getBasePricePerHour()))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Court not found"));
    }
}

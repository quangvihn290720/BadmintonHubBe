package com.badmintonhub.adapter.out.persistence.booking;

import com.badmintonhub.application.booking.port.out.CourtAvailabilityPort;
import com.badmintonhub.domain.court.CourtId;
import org.springframework.stereotype.Repository;

@Repository
class CourtAvailabilityAdapter implements CourtAvailabilityPort {

    private static final String AVAILABLE_STATUS = "AVAILABLE";

    private final CourtJpaRepository courtJpaRepository;

    CourtAvailabilityAdapter(final CourtJpaRepository courtJpaRepository) {
        this.courtJpaRepository = courtJpaRepository;
    }

    @Override
    public boolean isCourtAvailable(final CourtId courtId) {
        return courtJpaRepository.existsByIdAndStatus(courtId.value(), AVAILABLE_STATUS);
    }
}

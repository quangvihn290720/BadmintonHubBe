package com.badmintonhub.application.booking.port.out;

import com.badmintonhub.domain.court.CourtId;

public interface CourtAvailabilityPort {

    boolean isCourtAvailable(CourtId courtId);
}

package com.badmintonhub.application.court.port.out;

import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.shared.Money;

public interface CourtPricingPort {

    Money basePricePerHour(CourtId courtId);
}

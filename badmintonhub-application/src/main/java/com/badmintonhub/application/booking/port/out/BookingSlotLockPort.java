package com.badmintonhub.application.booking.port.out;

import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.shared.TimeRange;

public interface BookingSlotLockPort {

    boolean acquire(CourtId courtId, TimeRange timeRange);

    void release(CourtId courtId, TimeRange timeRange);
}

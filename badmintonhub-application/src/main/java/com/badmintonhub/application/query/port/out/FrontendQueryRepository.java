package com.badmintonhub.application.query.port.out;

import com.badmintonhub.application.query.result.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FrontendQueryRepository {
    List<CourtSummaryResult> listCourts();
    List<ServiceItemSummaryResult> listServiceItems();
    List<PromotionSummaryResult> listAvailablePromotions();
    Optional<BookingDetailResult> findBookingDetail(UUID bookingId);
    List<ScheduleBookingResult> schedule(LocalDate date);
}

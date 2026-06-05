package com.badmintonhub.application.query.service;

import com.badmintonhub.application.query.port.in.GetBookingDetailUseCase;
import com.badmintonhub.application.query.port.in.GetScheduleUseCase;
import com.badmintonhub.application.query.port.in.ListAvailablePromotionsUseCase;
import com.badmintonhub.application.query.port.in.ListCourtsUseCase;
import com.badmintonhub.application.query.port.in.ListServiceItemsUseCase;
import com.badmintonhub.application.query.port.out.FrontendQueryRepository;
import com.badmintonhub.application.query.result.BookingDetailResult;
import com.badmintonhub.application.query.result.CourtSummaryResult;
import com.badmintonhub.application.query.result.PromotionSummaryResult;
import com.badmintonhub.application.query.result.ScheduleBookingResult;
import com.badmintonhub.application.query.result.ServiceItemSummaryResult;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class FrontendQueryApplicationService implements ListCourtsUseCase, ListServiceItemsUseCase,
        ListAvailablePromotionsUseCase, GetBookingDetailUseCase, GetScheduleUseCase {

    private final FrontendQueryRepository repository;

    public FrontendQueryApplicationService(final FrontendQueryRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<CourtSummaryResult> listCourts() {
        return repository.listCourts();
    }

    @Override
    public List<ServiceItemSummaryResult> listServiceItems() {
        return repository.listServiceItems();
    }

    @Override
    public List<PromotionSummaryResult> listAvailablePromotions() {
        return repository.listAvailablePromotions();
    }

    @Override
    public BookingDetailResult getBookingDetail(final UUID bookingId) {
        return repository.findBookingDetail(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Booking not found"));
    }

    @Override
    public List<ScheduleBookingResult> getSchedule(final LocalDate date) {
        return repository.schedule(date);
    }
}

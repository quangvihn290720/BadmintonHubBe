package com.badmintonhub.adapter.in.web.query;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.query.port.in.GetBookingDetailUseCase;
import com.badmintonhub.application.query.port.in.GetScheduleUseCase;
import com.badmintonhub.application.query.port.in.ListAvailablePromotionsUseCase;
import com.badmintonhub.application.query.port.in.ListCourtsUseCase;
import com.badmintonhub.application.query.port.in.ListServiceItemsUseCase;
import com.badmintonhub.application.query.result.BookingDetailResult;
import com.badmintonhub.application.query.result.CourtSummaryResult;
import com.badmintonhub.application.query.result.PromotionSummaryResult;
import com.badmintonhub.application.query.result.ScheduleBookingResult;
import com.badmintonhub.application.query.result.ServiceItemSummaryResult;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class FrontendQueryController {

    private final ListCourtsUseCase listCourtsUseCase;
    private final ListServiceItemsUseCase listServiceItemsUseCase;
    private final ListAvailablePromotionsUseCase listAvailablePromotionsUseCase;
    private final GetBookingDetailUseCase getBookingDetailUseCase;
    private final GetScheduleUseCase getScheduleUseCase;

    public FrontendQueryController(
            final ListCourtsUseCase listCourtsUseCase,
            final ListServiceItemsUseCase listServiceItemsUseCase,
            final ListAvailablePromotionsUseCase listAvailablePromotionsUseCase,
            final GetBookingDetailUseCase getBookingDetailUseCase,
            final GetScheduleUseCase getScheduleUseCase) {
        this.listCourtsUseCase = listCourtsUseCase;
        this.listServiceItemsUseCase = listServiceItemsUseCase;
        this.listAvailablePromotionsUseCase = listAvailablePromotionsUseCase;
        this.getBookingDetailUseCase = getBookingDetailUseCase;
        this.getScheduleUseCase = getScheduleUseCase;
    }

    @GetMapping("/courts")
    public ApiResponse<List<CourtSummaryResult>> listCourts() {
        return ApiResponse.success(listCourtsUseCase.listCourts());
    }

    @GetMapping("/service-items")
    public ApiResponse<List<ServiceItemSummaryResult>> listServiceItems() {
        return ApiResponse.success(listServiceItemsUseCase.listServiceItems());
    }

    @GetMapping("/promotions/available")
    public ApiResponse<List<PromotionSummaryResult>> listAvailablePromotions() {
        return ApiResponse.success(listAvailablePromotionsUseCase.listAvailablePromotions());
    }

    @GetMapping("/bookings/{bookingId}")
    public ApiResponse<BookingDetailResponse> getBookingDetail(@PathVariable final UUID bookingId) {
        return ApiResponse.success(toResponse(getBookingDetailUseCase.getBookingDetail(bookingId)));
    }

    @GetMapping("/schedules")
    public ApiResponse<List<ScheduleBookingResult>> getSchedule(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate date) {
        return ApiResponse.success(getScheduleUseCase.getSchedule(date));
    }

    private BookingDetailResponse toResponse(final BookingDetailResult result) {
        return new BookingDetailResponse(
                result.id(),
                result.bookingCode(),
                result.customerId(),
                result.employeeId(),
                result.courtId(),
                result.promotionId(),
                result.startTime(),
                result.endTime(),
                result.actualEndTime(),
                result.depositAmount(),
                result.courtAmount(),
                result.overtimeAmount(),
                result.serviceAmount(),
                result.discountAmount(),
                result.finalAmount(),
                result.status(),
                result.cancelledReason(),
                result.serviceItems(),
                result.payments()
        );
    }
}

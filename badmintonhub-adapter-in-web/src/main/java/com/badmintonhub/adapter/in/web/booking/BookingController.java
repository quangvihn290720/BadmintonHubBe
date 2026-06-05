package com.badmintonhub.adapter.in.web.booking;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.booking.command.AddBookingServiceItemCommand;
import com.badmintonhub.application.booking.command.ApplyPromotionCommand;
import com.badmintonhub.application.booking.command.CancelBookingCommand;
import com.badmintonhub.application.booking.command.CheckInBookingCommand;
import com.badmintonhub.application.booking.command.CheckOutBookingCommand;
import com.badmintonhub.application.booking.command.CreateBookingCommand;
import com.badmintonhub.application.booking.port.in.AddBookingServiceItemUseCase;
import com.badmintonhub.application.booking.port.in.ApplyPromotionUseCase;
import com.badmintonhub.application.booking.port.in.CancelBookingUseCase;
import com.badmintonhub.application.booking.port.in.CheckInBookingUseCase;
import com.badmintonhub.application.booking.port.in.CheckOutBookingUseCase;
import com.badmintonhub.application.booking.port.in.CreateBookingUseCase;
import com.badmintonhub.application.booking.result.AddBookingServiceItemResult;
import com.badmintonhub.application.booking.result.ApplyPromotionResult;
import com.badmintonhub.application.booking.result.BookingStatusResult;
import com.badmintonhub.application.booking.result.CancelBookingResult;
import com.badmintonhub.application.booking.result.CheckOutBookingResult;
import com.badmintonhub.application.booking.result.CreateBookingResult;
import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.customer.CustomerId;
import com.badmintonhub.domain.employee.EmployeeId;
import com.badmintonhub.domain.payment.PaymentMethod;
import com.badmintonhub.domain.serviceitem.ServiceItemId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

  private final CreateBookingUseCase createBookingUseCase;
  private final CheckInBookingUseCase checkInBookingUseCase;
  private final AddBookingServiceItemUseCase addBookingServiceItemUseCase;
  private final CheckOutBookingUseCase checkOutBookingUseCase;
  private final ApplyPromotionUseCase applyPromotionUseCase;
  private final CancelBookingUseCase cancelBookingUseCase;

  public BookingController(
      final CreateBookingUseCase createBookingUseCase,
      final CheckInBookingUseCase checkInBookingUseCase,
      final AddBookingServiceItemUseCase addBookingServiceItemUseCase,
      final CheckOutBookingUseCase checkOutBookingUseCase,
      final ApplyPromotionUseCase applyPromotionUseCase,
      final CancelBookingUseCase cancelBookingUseCase) {
    this.createBookingUseCase = createBookingUseCase;
    this.checkInBookingUseCase = checkInBookingUseCase;
    this.addBookingServiceItemUseCase = addBookingServiceItemUseCase;
    this.checkOutBookingUseCase = checkOutBookingUseCase;
    this.applyPromotionUseCase = applyPromotionUseCase;
    this.cancelBookingUseCase = cancelBookingUseCase;
  }

  @PostMapping
  public ApiResponse<CreateBookingResponse> createBooking(
      @Valid @RequestBody final CreateBookingRequest request) {
    final CreateBookingResult result = createBookingUseCase.createBooking(toCommand(request));
    return ApiResponse.success(
        new CreateBookingResponse(result.bookingId().value(), result.bookingCode(),
            result.status()));
  }

  @PostMapping("/{bookingId}/check-in")
  public ApiResponse<BookingStatusResponse> checkInBooking(
      @PathVariable final UUID bookingId,
      final Principal principal) {
    final BookingStatusResult result = checkInBookingUseCase.checkIn(
        new CheckInBookingCommand(new BookingId(bookingId), currentEmployeeId(principal)));
    return ApiResponse.success(new BookingStatusResponse(
        result.bookingId().value(),
        result.bookingCode(),
        result.status()));
  }

  @PostMapping("/{bookingId}/service-items")
  public ApiResponse<AddBookingServiceItemResponse> addServiceItem(
      @PathVariable final UUID bookingId,
      @Valid @RequestBody final AddBookingServiceItemRequest request,
      final Principal principal) {
    final AddBookingServiceItemResult result = addBookingServiceItemUseCase.addServiceItem(
        new AddBookingServiceItemCommand(
            new BookingId(bookingId),
            currentEmployeeId(principal),
            new ServiceItemId(request.serviceItemId()),
            request.quantity(),
            request.note()));
    return ApiResponse.success(new AddBookingServiceItemResponse(
        result.bookingId().value(),
        result.serviceItemId().value(),
        result.quantity(),
        result.unitPrice().amount(),
        result.lineTotal().amount(),
        result.updatedBookingServiceAmount().amount()));
  }

  @PostMapping("/{bookingId}/check-out")
  public ApiResponse<CheckOutBookingResponse> checkOutBooking(
      @PathVariable final UUID bookingId,
      @Valid @RequestBody final CheckOutBookingRequest request,
      final Principal principal) {
    final CheckOutBookingResult result = checkOutBookingUseCase.checkOut(
        new CheckOutBookingCommand(
            new BookingId(bookingId),
            currentEmployeeId(principal),
            request.actualEndTime(),
            paymentMethodOrCash(request.paymentMethod()),
            request.transactionCode()));
    return ApiResponse.success(new CheckOutBookingResponse(
        result.bookingId().value(),
        result.bookingCode(),
        result.status(),
        result.courtAmount().amount(),
        result.overtimeAmount().amount(),
        result.serviceAmount().amount(),
        result.discountAmount().amount(),
        result.depositAmount().amount(),
        result.finalAmount().amount(),
        result.paymentId() == null ? null : result.paymentId().value()));
  }

  @PostMapping("/{bookingId}/promotion")
  public ApiResponse<ApplyPromotionResponse> applyPromotion(
      @PathVariable final UUID bookingId,
      @Valid @RequestBody final ApplyPromotionRequest request,
      final Principal principal) {
    final ApplyPromotionResult result = applyPromotionUseCase.applyPromotion(
        new ApplyPromotionCommand(new BookingId(bookingId), currentEmployeeId(principal),
            request.promotionCode()));
    return ApiResponse.success(new ApplyPromotionResponse(
        result.bookingId().value(),
        result.promotionCode(),
        result.discountAmount().amount(),
        result.status()));
  }

  @PostMapping("/{bookingId}/cancel")
  public ApiResponse<CancelBookingResponse> cancelBooking(
      @PathVariable final UUID bookingId,
      @Valid @RequestBody final CancelBookingRequest request,
      final Principal principal) {
    final CancelBookingResult result = cancelBookingUseCase.cancelBooking(
        new CancelBookingCommand(
            new BookingId(bookingId),
            currentEmployeeId(principal),
            request.reason(),
            request.refundAmount() == null ? Money.zero() : Money.of(request.refundAmount()),
            paymentMethodOrCash(request.refundPaymentMethod()),
            request.transactionCode()));
    return ApiResponse.success(new CancelBookingResponse(
        result.bookingId().value(),
        result.bookingCode(),
        result.status(),
        result.cancelledReason(),
        result.refundAmount().amount(),
        result.refundPaymentId() == null ? null : result.refundPaymentId().value()));
  }

  private CreateBookingCommand toCommand(final CreateBookingRequest request) {
    return new CreateBookingCommand(
        request.customerId() == null ? null : new CustomerId(request.customerId()),
        new EmployeeId(request.employeeId()),
        new CourtId(request.courtId()),
        new TimeRange(request.startTime(), request.endTime()),
        request.depositAmount() == null ? Money.zero() : Money.of(request.depositAmount()),
        paymentMethodOrCash(request.depositPaymentMethod()),
        request.depositTransactionCode()
    );
  }

  private EmployeeId currentEmployeeId(final Principal principal) {
    if (principal == null || principal.getName() == null) {
      throw new BusinessException(ErrorCode.UNAUTHORIZED, "Authenticated employee is required");
    }
    return new EmployeeId(UUID.fromString(principal.getName()));
  }

  private PaymentMethod paymentMethodOrCash(final String value) {
    if (value == null || value.isBlank()) {
      return PaymentMethod.CASH;
    }
    return PaymentMethod.valueOf(value.trim().toUpperCase());
  }
}

package com.badmintonhub.domain.booking;

import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.customer.CustomerId;
import com.badmintonhub.domain.employee.EmployeeId;
import com.badmintonhub.domain.promotion.PromotionId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import java.time.LocalDateTime;
import java.util.Objects;

public class Booking {

  private final BookingId id;
  private final String bookingCode;
  private final CustomerId customerId;
  private final EmployeeId employeeId;
  private final CourtId courtId;
  private final TimeRange timeRange;

  private LocalDateTime actualEndTime;
  private Money depositAmount;
  private Money courtAmount;
  private Money overtimeAmount;
  private Money serviceAmount;
  private Money discountAmount;
  private Money finalAmount;
  private PromotionId promotionId;
  private BookingStatus status;
  private String cancelledReason;

  private Booking(final BookingId id, final String bookingCode, final CustomerId customerId,
      final EmployeeId employeeId, final CourtId courtId, final TimeRange timeRange) {
    this.id = Objects.requireNonNull(id);
    this.bookingCode = validateBookingCode(bookingCode);
    this.customerId = customerId;
    this.employeeId = Objects.requireNonNull(employeeId);
    this.courtId = Objects.requireNonNull(courtId);
    this.timeRange = Objects.requireNonNull(timeRange);

    this.depositAmount = Money.zero();
    this.courtAmount = Money.zero();
    this.overtimeAmount = Money.zero();
    this.serviceAmount = Money.zero();
    this.discountAmount = Money.zero();
    this.finalAmount = Money.zero();
    this.status = BookingStatus.PENDING_DEPOSIT;
  }

  public static Booking create(final String bookingCode, final CustomerId customerId,
      final EmployeeId employeeId, final CourtId courtId, final TimeRange timeRange) {
    return new Booking(BookingId.newId(), bookingCode, customerId, employeeId, courtId, timeRange);
  }

  public static Booking restore(final BookingId id, final String bookingCode,
      final CustomerId customerId, final EmployeeId employeeId, final CourtId courtId,
      final TimeRange timeRange, final LocalDateTime actualEndTime, final Money depositAmount,
      final Money courtAmount, final Money overtimeAmount, final Money serviceAmount,
      final Money discountAmount, final Money finalAmount, final BookingStatus status,
      final String cancelledReason) {
    return restore(id, bookingCode, customerId, employeeId, courtId, timeRange, actualEndTime,
        depositAmount, courtAmount, overtimeAmount, serviceAmount, discountAmount, finalAmount,
        status, cancelledReason, null);
  }

  public static Booking restore(final BookingId id, final String bookingCode,
      final CustomerId customerId, final EmployeeId employeeId, final CourtId courtId,
      final TimeRange timeRange, final LocalDateTime actualEndTime, final Money depositAmount,
      final Money courtAmount, final Money overtimeAmount, final Money serviceAmount,
      final Money discountAmount, final Money finalAmount, final BookingStatus status,
      final String cancelledReason, final PromotionId promotionId) {
    final Booking booking = new Booking(id, bookingCode, customerId, employeeId, courtId,
        timeRange);
    booking.actualEndTime = actualEndTime;
    booking.depositAmount = Objects.requireNonNull(depositAmount);
    booking.courtAmount = Objects.requireNonNull(courtAmount);
    booking.overtimeAmount = Objects.requireNonNull(overtimeAmount);
    booking.serviceAmount = Objects.requireNonNull(serviceAmount);
    booking.discountAmount = Objects.requireNonNull(discountAmount);
    booking.finalAmount = Objects.requireNonNull(finalAmount);
    booking.status = Objects.requireNonNull(status);
    booking.cancelledReason = cancelledReason;
    booking.promotionId = promotionId;
    return booking;
  }

  public void confirmDeposit(final Money depositAmount) {
    if (status != BookingStatus.PENDING_DEPOSIT) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR,
          "Only pending booking can be deposited");
    }

    this.depositAmount = Objects.requireNonNull(depositAmount);
    this.status = BookingStatus.DEPOSITED;
  }

  public void checkIn() {
    if (status != BookingStatus.DEPOSITED) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR,
          "Only deposited booking can be checked in");
    }

    this.status = BookingStatus.PLAYING;
  }

  public void addServiceAmount(final Money lineTotal) {
    if (status != BookingStatus.PLAYING) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR,
          "Only playing booking can add service items");
    }

    this.serviceAmount = serviceAmount.add(Objects.requireNonNull(lineTotal));
  }

  public void complete(final LocalDateTime actualEndTime, final Money courtAmount,
      final Money overtimeAmount, final Money serviceAmount, final Money discountAmount) {
    if (status != BookingStatus.PLAYING) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR,
          "Only playing booking can be completed");
    }

    this.actualEndTime = Objects.requireNonNull(actualEndTime);
    this.courtAmount = Objects.requireNonNull(courtAmount);
    this.overtimeAmount = Objects.requireNonNull(overtimeAmount);
    this.serviceAmount = Objects.requireNonNull(serviceAmount);
    this.discountAmount = Objects.requireNonNull(discountAmount);

    this.finalAmount = courtAmount.add(overtimeAmount).add(serviceAmount).subtract(discountAmount)
        .subtract(depositAmount);

    this.status = BookingStatus.COMPLETED;
  }

  public void applyPromotion(final PromotionId promotionId, final Money discountAmount) {
    if (status != BookingStatus.PENDING_DEPOSIT && status != BookingStatus.DEPOSITED
        && status != BookingStatus.PLAYING) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR,
          "Promotion can only be applied to active booking");
    }

    this.promotionId = Objects.requireNonNull(promotionId);
    this.discountAmount = Objects.requireNonNull(discountAmount);
  }

  public void cancel(final String reason) {
    if (status == BookingStatus.COMPLETED) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR,
          "Completed booking cannot be cancelled");
    }

    if (status == BookingStatus.CANCELLED) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Booking is already cancelled");
    }

    if (status == BookingStatus.PLAYING) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Playing booking cannot be cancelled");
    }

    this.cancelledReason = reason;
    this.status = BookingStatus.CANCELLED;
  }

  private String validateBookingCode(final String bookingCode) {
    if (bookingCode == null || bookingCode.isBlank()) {
      throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Booking code must not be blank");
    }

    return bookingCode;
  }

  public BookingId getId() {
    return id;
  }

  public String getBookingCode() {
    return bookingCode;
  }

  public CustomerId getCustomerId() {
    return customerId;
  }

  public EmployeeId getEmployeeId() {
    return employeeId;
  }

  public CourtId getCourtId() {
    return courtId;
  }

  public TimeRange getTimeRange() {
    return timeRange;
  }

  public LocalDateTime getActualEndTime() {
    return actualEndTime;
  }

  public Money getDepositAmount() {
    return depositAmount;
  }

  public Money getCourtAmount() {
    return courtAmount;
  }

  public Money getOvertimeAmount() {
    return overtimeAmount;
  }

  public Money getServiceAmount() {
    return serviceAmount;
  }

  public Money getDiscountAmount() {
    return discountAmount;
  }

  public Money getFinalAmount() {
    return finalAmount;
  }

  public PromotionId getPromotionId() {
    return promotionId;
  }

  public BookingStatus getStatus() {
    return status;
  }

  public String getCancelledReason() {
    return cancelledReason;
  }
}

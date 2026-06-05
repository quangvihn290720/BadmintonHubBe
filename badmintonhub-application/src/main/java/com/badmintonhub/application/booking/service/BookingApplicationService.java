package com.badmintonhub.application.booking.service;

import com.badmintonhub.application.booking.command.CreateBookingCommand;
import com.badmintonhub.application.booking.port.in.CreateBookingUseCase;
import com.badmintonhub.application.booking.port.out.BookingCodeGenerator;
import com.badmintonhub.application.booking.port.out.BookingEventPublisher;
import com.badmintonhub.application.booking.port.out.BookingRepository;
import com.badmintonhub.application.booking.port.out.BookingSlotLockPort;
import com.badmintonhub.application.booking.port.out.CourtAvailabilityPort;
import com.badmintonhub.application.booking.result.CreateBookingResult;
import com.badmintonhub.application.payment.port.out.PaymentRepository;
import com.badmintonhub.domain.booking.Booking;
import com.badmintonhub.domain.payment.Payment;
import com.badmintonhub.domain.payment.PaymentType;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import java.util.Objects;

public class BookingApplicationService implements CreateBookingUseCase {

  private final BookingRepository bookingRepository;
  private final CourtAvailabilityPort courtAvailabilityPort;
  private final BookingCodeGenerator bookingCodeGenerator;
  private final BookingSlotLockPort bookingSlotLockPort;
  private final BookingEventPublisher bookingEventPublisher;
  private final PaymentRepository paymentRepository;

  public BookingApplicationService(final BookingRepository bookingRepository,
      final CourtAvailabilityPort courtAvailabilityPort,
      final BookingCodeGenerator bookingCodeGenerator,
      final BookingSlotLockPort bookingSlotLockPort,
      final BookingEventPublisher bookingEventPublisher,
      final PaymentRepository paymentRepository) {
    this.bookingRepository = Objects.requireNonNull(bookingRepository);
    this.courtAvailabilityPort = Objects.requireNonNull(courtAvailabilityPort);
    this.bookingCodeGenerator = Objects.requireNonNull(bookingCodeGenerator);
    this.bookingSlotLockPort = Objects.requireNonNull(bookingSlotLockPort);
    this.bookingEventPublisher = Objects.requireNonNull(bookingEventPublisher);
    this.paymentRepository = Objects.requireNonNull(paymentRepository);
  }

  @Override
  public CreateBookingResult createBooking(final CreateBookingCommand command) {
    Objects.requireNonNull(command);

    if (!courtAvailabilityPort.isCourtAvailable(command.courtId())) {
      throw new BusinessException(ErrorCode.COURT_UNAVAILABLE, "Court is unavailable");
    }

    final boolean locked = bookingSlotLockPort.acquire(command.courtId(), command.timeRange());

    if (!locked) {
      throw new BusinessException(ErrorCode.BOOKING_TIME_CONFLICT,
          "This court is being booked by another request");
    }

    try {
      validateNoOverlappingBooking(command);

      final Booking booking = Booking.create(bookingCodeGenerator.generate(), command.customerId(),
          command.employeeId(), command.courtId(), command.timeRange());

      if (command.depositAmount().amount().signum() > 0) {
        booking.confirmDeposit(command.depositAmount());
      }

      final Booking savedBooking = bookingRepository.save(booking);

      if (command.depositAmount().amount().signum() > 0) {
        final Payment payment = Payment.success(savedBooking.getId(), savedBooking.getEmployeeId(),
            PaymentType.DEPOSIT, command.depositPaymentMethod(), command.depositAmount(),
            command.depositTransactionCode());
        final Payment savedPayment = paymentRepository.save(payment);
        bookingEventPublisher.publishPaymentCreated(savedPayment);
      }

      bookingEventPublisher.publishBookingCreated(savedBooking);

      return new CreateBookingResult(savedBooking.getId(), savedBooking.getBookingCode(),
          savedBooking.getStatus());
    } finally {
      bookingSlotLockPort.release(command.courtId(), command.timeRange());
    }
  }

  private void validateNoOverlappingBooking(final CreateBookingCommand command) {
    final boolean existsOverlappingBooking = bookingRepository.existsOverlappingBooking(
        command.courtId(), command.timeRange());

    if (existsOverlappingBooking) {
      throw new BusinessException(ErrorCode.BOOKING_TIME_CONFLICT,
          "This court already has a booking in the selected time range");
    }
  }
}

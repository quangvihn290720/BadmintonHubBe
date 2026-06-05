package com.badmintonhub.application.booking.service;

import com.badmintonhub.application.booking.command.CreateBookingCommand;
import com.badmintonhub.application.payment.port.out.PaymentRepository;
import com.badmintonhub.application.booking.port.out.*;
import com.badmintonhub.application.booking.result.CreateBookingResult;
import com.badmintonhub.domain.booking.Booking;
import com.badmintonhub.domain.booking.BookingStatus;
import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.employee.EmployeeId;
import com.badmintonhub.domain.payment.Payment;
import com.badmintonhub.domain.payment.PaymentType;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingApplicationServiceTest {

    private static final String BOOKING_CODE = "BK-20260605-000001";

    private static final CourtId COURT_ID = new CourtId(UUID.fromString("22222222-2222-2222-2222-222222222222"));

    private static final EmployeeId EMPLOYEE_ID = new EmployeeId(UUID.fromString("11111111-1111-1111-1111-111111111111"));

    private static final TimeRange TIME_RANGE = new TimeRange(LocalDateTime.of(2026, 6, 5, 18, 0), LocalDateTime.of(2026, 6, 5, 20, 0));

    private BookingRepository bookingRepository;
    private CourtAvailabilityPort courtAvailabilityPort;
    private BookingCodeGenerator bookingCodeGenerator;
    private BookingSlotLockPort bookingSlotLockPort;
    private BookingEventPublisher bookingEventPublisher;
    private PaymentRepository paymentRepository;
    private BookingApplicationService service;

    @BeforeEach
    void setUp() {
        bookingRepository = mock(BookingRepository.class);
        courtAvailabilityPort = mock(CourtAvailabilityPort.class);
        bookingCodeGenerator = mock(BookingCodeGenerator.class);
        bookingSlotLockPort = mock(BookingSlotLockPort.class);
        bookingEventPublisher = mock(BookingEventPublisher.class);
        paymentRepository = mock(PaymentRepository.class);

        service = new BookingApplicationService(bookingRepository, courtAvailabilityPort, bookingCodeGenerator, bookingSlotLockPort, bookingEventPublisher, paymentRepository);
    }

    @Test
    void createBookingShouldCreatePendingBookingWhenNoDepositProvided() {
        when(courtAvailabilityPort.isCourtAvailable(COURT_ID)).thenReturn(true);
        when(bookingSlotLockPort.acquire(COURT_ID, TIME_RANGE)).thenReturn(true);
        when(bookingRepository.existsOverlappingBooking(COURT_ID, TIME_RANGE)).thenReturn(false);
        when(bookingCodeGenerator.generate()).thenReturn(BOOKING_CODE);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final CreateBookingCommand command = new CreateBookingCommand(null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, Money.zero());

        final CreateBookingResult result = service.createBooking(command);

        assertNotNull(result.bookingId());
        assertEquals(BOOKING_CODE, result.bookingCode());
        assertEquals(BookingStatus.PENDING_DEPOSIT, result.status());

        verify(bookingRepository).save(any(Booking.class));
        verify(paymentRepository, never()).save(any());
        verify(bookingEventPublisher).publishBookingCreated(any(Booking.class));
        verify(bookingSlotLockPort).release(COURT_ID, TIME_RANGE);
    }

    @Test
    void createBookingShouldCreateDepositedBookingWhenDepositProvided() {
        when(courtAvailabilityPort.isCourtAvailable(COURT_ID)).thenReturn(true);
        when(bookingSlotLockPort.acquire(COURT_ID, TIME_RANGE)).thenReturn(true);
        when(bookingRepository.existsOverlappingBooking(COURT_ID, TIME_RANGE)).thenReturn(false);
        when(bookingCodeGenerator.generate()).thenReturn(BOOKING_CODE);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final CreateBookingCommand command = new CreateBookingCommand(null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, Money.of(BigDecimal.valueOf(50000)));

        final CreateBookingResult result = service.createBooking(command);

        assertNotNull(result.bookingId());
        assertEquals(BOOKING_CODE, result.bookingCode());
        assertEquals(BookingStatus.DEPOSITED, result.status());

        verify(bookingRepository).save(any(Booking.class));
        verify(paymentRepository).save(org.mockito.ArgumentMatchers.argThat(payment -> payment.getType() == PaymentType.DEPOSIT));
        verify(bookingEventPublisher).publishBookingCreated(any(Booking.class));
        verify(bookingSlotLockPort).release(COURT_ID, TIME_RANGE);
    }

    @Test
    void createBookingShouldRejectWhenCourtUnavailable() {
        when(courtAvailabilityPort.isCourtAvailable(COURT_ID)).thenReturn(false);

        final CreateBookingCommand command = new CreateBookingCommand(null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, Money.zero());

        final BusinessException exception = assertThrows(BusinessException.class, () -> service.createBooking(command));

        assertEquals(ErrorCode.COURT_UNAVAILABLE, exception.getErrorCode());

        verify(bookingSlotLockPort, never()).acquire(any(), any());
        verify(bookingRepository, never()).save(any());
        verify(bookingEventPublisher, never()).publishBookingCreated(any());
    }

    @Test
    void createBookingShouldRejectWhenSlotCannotBeLocked() {
        when(courtAvailabilityPort.isCourtAvailable(COURT_ID)).thenReturn(true);
        when(bookingSlotLockPort.acquire(COURT_ID, TIME_RANGE)).thenReturn(false);

        final CreateBookingCommand command = new CreateBookingCommand(null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, Money.zero());

        final BusinessException exception = assertThrows(BusinessException.class, () -> service.createBooking(command));

        assertEquals(ErrorCode.BOOKING_TIME_CONFLICT, exception.getErrorCode());

        verify(bookingRepository, never()).save(any());
        verify(bookingEventPublisher, never()).publishBookingCreated(any());
        verify(bookingSlotLockPort, never()).release(COURT_ID, TIME_RANGE);
    }

    @Test
    void createBookingShouldRejectWhenOverlappingBookingExists() {
        when(courtAvailabilityPort.isCourtAvailable(COURT_ID)).thenReturn(true);
        when(bookingSlotLockPort.acquire(COURT_ID, TIME_RANGE)).thenReturn(true);
        when(bookingRepository.existsOverlappingBooking(COURT_ID, TIME_RANGE)).thenReturn(true);

        final CreateBookingCommand command = new CreateBookingCommand(null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, Money.zero());

        final BusinessException exception = assertThrows(BusinessException.class, () -> service.createBooking(command));

        assertEquals(ErrorCode.BOOKING_TIME_CONFLICT, exception.getErrorCode());

        verify(bookingRepository, never()).save(any());
        verify(bookingEventPublisher, never()).publishBookingCreated(any());
        verify(bookingSlotLockPort).release(COURT_ID, TIME_RANGE);
    }

    @Test
    void createBookingShouldReleaseSlotWhenSaveFails() {
        when(courtAvailabilityPort.isCourtAvailable(COURT_ID)).thenReturn(true);
        when(bookingSlotLockPort.acquire(COURT_ID, TIME_RANGE)).thenReturn(true);
        when(bookingRepository.existsOverlappingBooking(COURT_ID, TIME_RANGE)).thenReturn(false);
        when(bookingCodeGenerator.generate()).thenReturn(BOOKING_CODE);
        when(bookingRepository.save(any(Booking.class))).thenThrow(new RuntimeException("Database error"));

        final CreateBookingCommand command = new CreateBookingCommand(null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, Money.zero());

        assertThrows(RuntimeException.class, () -> service.createBooking(command));

        verify(bookingSlotLockPort).release(COURT_ID, TIME_RANGE);
        verify(bookingEventPublisher, never()).publishBookingCreated(any());
    }
}

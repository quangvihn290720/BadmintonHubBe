package com.badmintonhub.application.booking.service;

import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.application.booking.command.ApplyPromotionCommand;
import com.badmintonhub.application.booking.command.CancelBookingCommand;
import com.badmintonhub.application.booking.port.out.BookingEventPublisher;
import com.badmintonhub.application.booking.port.out.BookingRepository;
import com.badmintonhub.application.booking.result.ApplyPromotionResult;
import com.badmintonhub.application.booking.result.CancelBookingResult;
import com.badmintonhub.application.court.port.out.CourtPricingPort;
import com.badmintonhub.application.payment.port.out.PaymentRepository;
import com.badmintonhub.application.promotion.port.out.PromotionRepository;
import com.badmintonhub.domain.booking.Booking;
import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.booking.BookingStatus;
import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.employee.EmployeeId;
import com.badmintonhub.domain.payment.Payment;
import com.badmintonhub.domain.payment.PaymentMethod;
import com.badmintonhub.domain.payment.PaymentType;
import com.badmintonhub.domain.promotion.DiscountType;
import com.badmintonhub.domain.promotion.Promotion;
import com.badmintonhub.domain.promotion.PromotionId;
import com.badmintonhub.domain.promotion.PromotionStatus;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingPromotionCancellationApplicationServiceTest {

    private static final BookingId BOOKING_ID = new BookingId(UUID.fromString("33333333-3333-3333-3333-333333333333"));
    private static final PromotionId PROMOTION_ID = new PromotionId(UUID.fromString("66666666-6666-6666-6666-666666666666"));
    private static final EmployeeId EMPLOYEE_ID = new EmployeeId(UUID.fromString("11111111-1111-1111-1111-111111111111"));
    private static final CourtId COURT_ID = new CourtId(UUID.fromString("22222222-2222-2222-2222-222222222222"));
    private static final TimeRange TIME_RANGE = new TimeRange(LocalDateTime.of(2026, 6, 5, 18, 0), LocalDateTime.of(2026, 6, 5, 20, 0));

    private BookingRepository bookingRepository;
    private PromotionRepository promotionRepository;
    private PaymentRepository paymentRepository;
    private CourtPricingPort courtPricingPort;
    private BookingPromotionCancellationApplicationService service;

    @BeforeEach
    void setUp() {
        bookingRepository = mock(BookingRepository.class);
        promotionRepository = mock(PromotionRepository.class);
        paymentRepository = mock(PaymentRepository.class);
        courtPricingPort = mock(CourtPricingPort.class);
        service = new BookingPromotionCancellationApplicationService(
                bookingRepository,
                promotionRepository,
                paymentRepository,
                courtPricingPort,
                mock(BookingEventPublisher.class),
                mock(AuditLogPort.class)
        );
    }

    @Test
    void applyFixedPromotionStoresDiscountAndConsumesPromotionAtomically() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(playingBooking()));
        when(promotionRepository.findByCode("SAVE50")).thenReturn(Optional.of(activePromotion(DiscountType.FIXED_AMOUNT, BigDecimal.valueOf(50000))));
        when(promotionRepository.consumeIfAvailable(PROMOTION_ID)).thenReturn(true);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final ApplyPromotionResult result = service.applyPromotion(new ApplyPromotionCommand(BOOKING_ID, EMPLOYEE_ID, "SAVE50"));

        assertEquals("SAVE50", result.promotionCode());
        assertEquals(BigDecimal.valueOf(50000).setScale(2), result.discountAmount().amount());
        assertEquals(BookingStatus.PLAYING, result.status());
        verify(promotionRepository).consumeIfAvailable(PROMOTION_ID);
        verify(bookingRepository).save(argThat(booking -> booking.getPromotionId().equals(PROMOTION_ID)));
    }

    @Test
    void applyPercentagePromotionCalculatesDiscountFromPayableAmount() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(playingBooking()));
        when(promotionRepository.findByCode("TEN")).thenReturn(Optional.of(activePromotion(DiscountType.PERCENTAGE, BigDecimal.TEN)));
        when(promotionRepository.consumeIfAvailable(PROMOTION_ID)).thenReturn(true);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final ApplyPromotionResult result = service.applyPromotion(new ApplyPromotionCommand(BOOKING_ID, EMPLOYEE_ID, "TEN"));

        assertEquals(BigDecimal.valueOf(15000).setScale(2), result.discountAmount().amount());
    }

    @Test
    void applyPromotionToDepositedBookingUsesScheduledCourtAmount() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(depositedBooking()));
        when(promotionRepository.findByCode("TEN")).thenReturn(Optional.of(activePromotion(DiscountType.PERCENTAGE, BigDecimal.TEN)));
        when(promotionRepository.consumeIfAvailable(PROMOTION_ID)).thenReturn(true);
        when(courtPricingPort.basePricePerHour(COURT_ID)).thenReturn(Money.of(BigDecimal.valueOf(100000)));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final ApplyPromotionResult result = service.applyPromotion(new ApplyPromotionCommand(BOOKING_ID, EMPLOYEE_ID, "TEN"));

        assertEquals(BigDecimal.valueOf(15000).setScale(2), result.discountAmount().amount());
    }

    @Test
    void applyPromotionRejectsUnavailablePromotionWhenAtomicConsumeFails() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(playingBooking()));
        when(promotionRepository.findByCode("SAVE50")).thenReturn(Optional.of(activePromotion(DiscountType.FIXED_AMOUNT, BigDecimal.valueOf(50000))));
        when(promotionRepository.consumeIfAvailable(PROMOTION_ID)).thenReturn(false);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.applyPromotion(new ApplyPromotionCommand(BOOKING_ID, EMPLOYEE_ID, "SAVE50")));

        assertEquals(ErrorCode.PROMOTION_NOT_AVAILABLE, exception.getErrorCode());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void applyPromotionRejectsCompletedBooking() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(completedBooking()));
        when(promotionRepository.findByCode("SAVE50")).thenReturn(Optional.of(activePromotion(DiscountType.FIXED_AMOUNT, BigDecimal.valueOf(50000))));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.applyPromotion(new ApplyPromotionCommand(BOOKING_ID, EMPLOYEE_ID, "SAVE50")));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
    }

    @Test
    void cancelDepositedBookingWithRefundCreatesRefundPayment() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(depositedBooking()));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final CancelBookingResult result = service.cancelBooking(new CancelBookingCommand(
                BOOKING_ID, EMPLOYEE_ID, "customer requested", Money.of(BigDecimal.valueOf(50000)), PaymentMethod.CASH, "RF-1"));

        assertEquals(BookingStatus.CANCELLED, result.status());
        verify(paymentRepository).save(argThat(payment -> payment.getType() == PaymentType.REFUND
                && payment.getAmount().amount().compareTo(BigDecimal.valueOf(50000).setScale(2)) == 0));
    }

    @Test
    void cancelCompletedBookingIsRejected() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(completedBooking()));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.cancelBooking(new CancelBookingCommand(BOOKING_ID, EMPLOYEE_ID, "late", Money.zero(), PaymentMethod.CASH, null)));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
    }

    @Test
    void cancelPlayingBookingIsRejectedForNow() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(playingBooking()));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.cancelBooking(new CancelBookingCommand(BOOKING_ID, EMPLOYEE_ID, "late", Money.zero(), PaymentMethod.CASH, null)));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
    }

    private Promotion activePromotion(final DiscountType type, final BigDecimal value) {
        return new Promotion(PROMOTION_ID, "SAVE50", type, Money.of(value), 3,
                LocalDateTime.of(2026, 6, 6, 0, 0), PromotionStatus.ACTIVE);
    }

    private Booking depositedBooking() {
        return Booking.restore(BOOKING_ID, "BK-1", null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, null,
                Money.of(BigDecimal.valueOf(50000)), Money.zero(), Money.zero(), Money.zero(),
                Money.zero(), Money.zero(), BookingStatus.DEPOSITED, null, null);
    }

    private Booking playingBooking() {
        return Booking.restore(BOOKING_ID, "BK-1", null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, null,
                Money.of(BigDecimal.valueOf(50000)), Money.of(BigDecimal.valueOf(200000)),
                Money.zero(), Money.zero(), Money.zero(), Money.zero(), BookingStatus.PLAYING, null, null);
    }

    private Booking completedBooking() {
        return Booking.restore(BOOKING_ID, "BK-1", null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, null,
                Money.of(BigDecimal.valueOf(50000)), Money.of(BigDecimal.valueOf(200000)),
                Money.zero(), Money.zero(), Money.zero(), Money.of(BigDecimal.valueOf(150000)),
                BookingStatus.COMPLETED, null, null);
    }
}

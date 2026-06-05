package com.badmintonhub.application.booking.service;

import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.application.booking.command.ApplyPromotionCommand;
import com.badmintonhub.application.booking.command.CancelBookingCommand;
import com.badmintonhub.application.booking.port.in.ApplyPromotionUseCase;
import com.badmintonhub.application.booking.port.in.CancelBookingUseCase;
import com.badmintonhub.application.booking.port.out.BookingEventPublisher;
import com.badmintonhub.application.booking.port.out.BookingRepository;
import com.badmintonhub.application.booking.result.ApplyPromotionResult;
import com.badmintonhub.application.booking.result.CancelBookingResult;
import com.badmintonhub.application.court.port.out.CourtPricingPort;
import com.badmintonhub.application.payment.port.out.PaymentRepository;
import com.badmintonhub.application.promotion.port.out.PromotionRepository;
import com.badmintonhub.domain.booking.Booking;
import com.badmintonhub.domain.booking.BookingStatus;
import com.badmintonhub.domain.employee.EmployeeId;
import com.badmintonhub.domain.payment.Payment;
import com.badmintonhub.domain.payment.PaymentMethod;
import com.badmintonhub.domain.payment.PaymentType;
import com.badmintonhub.domain.promotion.Promotion;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Objects;

public class BookingPromotionCancellationApplicationService implements ApplyPromotionUseCase, CancelBookingUseCase {

    private final BookingRepository bookingRepository;
    private final PromotionRepository promotionRepository;
    private final PaymentRepository paymentRepository;
    private final CourtPricingPort courtPricingPort;
    private final BookingEventPublisher bookingEventPublisher;
    private final AuditLogPort auditLogPort;

    public BookingPromotionCancellationApplicationService(
            final BookingRepository bookingRepository,
            final PromotionRepository promotionRepository,
            final PaymentRepository paymentRepository,
            final CourtPricingPort courtPricingPort,
            final BookingEventPublisher bookingEventPublisher,
            final AuditLogPort auditLogPort
    ) {
        this.bookingRepository = Objects.requireNonNull(bookingRepository);
        this.promotionRepository = Objects.requireNonNull(promotionRepository);
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.courtPricingPort = Objects.requireNonNull(courtPricingPort);
        this.bookingEventPublisher = Objects.requireNonNull(bookingEventPublisher);
        this.auditLogPort = Objects.requireNonNull(auditLogPort);
    }

    @Override
    public ApplyPromotionResult applyPromotion(final ApplyPromotionCommand command) {
        final Booking booking = findBooking(command.bookingId());
        if (booking.getStatus() != BookingStatus.PENDING_DEPOSIT
                && booking.getStatus() != BookingStatus.DEPOSITED
                && booking.getStatus() != BookingStatus.PLAYING) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Promotion can only be applied to active booking");
        }
        final Promotion promotion = promotionRepository.findByCode(command.promotionCode())
                .orElseThrow(() -> new BusinessException(ErrorCode.PROMOTION_NOT_AVAILABLE, "Promotion not available"));
        if (!promotion.isAvailable(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.PROMOTION_NOT_AVAILABLE, "Promotion not available");
        }

        final Money discountAmount = promotion.calculateDiscount(payableAmount(booking));
        if (!promotionRepository.consumeIfAvailable(promotion.id())) {
            throw new BusinessException(ErrorCode.PROMOTION_NOT_AVAILABLE, "Promotion not available");
        }

        booking.applyPromotion(promotion.id(), discountAmount);
        final Booking savedBooking = bookingRepository.save(booking);
        bookingEventPublisher.publishPromotionApplied(savedBooking, promotion.code());
        auditLogPort.record(command.employeeId().value(), "PROMOTION_APPLIED", "Booking",
                savedBooking.getId().value(), "{\"promotionCode\":\"%s\"}".formatted(promotion.code()));

        return new ApplyPromotionResult(savedBooking.getId(), promotion.code(),
                savedBooking.getDiscountAmount(), savedBooking.getStatus());
    }

    @Override
    public CancelBookingResult cancelBooking(final CancelBookingCommand command) {
        final Booking booking = findBooking(command.bookingId());
        booking.cancel(command.reason());
        final Booking savedBooking = bookingRepository.save(booking);

        Payment refundPayment = null;
        final Money refundAmount = command.refundAmount() == null ? Money.zero() : command.refundAmount();
        if (refundAmount.amount().signum() > 0) {
            final EmployeeId employeeId = command.employeeId();
            refundPayment = paymentRepository.save(Payment.success(savedBooking.getId(), employeeId,
                    PaymentType.REFUND, paymentMethod(command), refundAmount, command.transactionCode()));
            bookingEventPublisher.publishPaymentCreated(refundPayment);
            auditLogPort.record(employeeId.value(), "REFUND_PAYMENT_CREATED", "Payment",
                    refundPayment.getId().value(), "{\"type\":\"REFUND\"}");
        }

        bookingEventPublisher.publishBookingCancelled(savedBooking);
        auditLogPort.record(command.employeeId().value(), "BOOKING_CANCELLED", "Booking",
                savedBooking.getId().value(), "{\"status\":\"CANCELLED\"}");

        return new CancelBookingResult(savedBooking.getId(), savedBooking.getBookingCode(),
                savedBooking.getStatus(), savedBooking.getCancelledReason(), refundAmount,
                refundPayment == null ? null : refundPayment.getId());
    }

    private Booking findBooking(final com.badmintonhub.domain.booking.BookingId bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Booking not found"));
    }

    private Money payableAmount(final Booking booking) {
        return effectiveCourtAmount(booking).add(booking.getOvertimeAmount()).add(booking.getServiceAmount())
                .subtract(booking.getDepositAmount());
    }

    private Money effectiveCourtAmount(final Booking booking) {
        if (booking.getCourtAmount().amount().signum() > 0) {
            return booking.getCourtAmount();
        }
        final long minutes = Duration.between(booking.getTimeRange().startTime(), booking.getTimeRange().endTime()).toMinutes();
        final BigDecimal hours = BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        return courtPricingPort.basePricePerHour(booking.getCourtId()).multiply(hours);
    }

    private PaymentMethod paymentMethod(final CancelBookingCommand command) {
        return command.refundPaymentMethod() == null ? PaymentMethod.CASH : command.refundPaymentMethod();
    }
}

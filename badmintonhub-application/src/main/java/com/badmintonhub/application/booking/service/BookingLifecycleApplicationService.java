package com.badmintonhub.application.booking.service;

import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.application.booking.command.AddBookingServiceItemCommand;
import com.badmintonhub.application.booking.command.CheckInBookingCommand;
import com.badmintonhub.application.booking.command.CheckOutBookingCommand;
import com.badmintonhub.application.booking.port.in.AddBookingServiceItemUseCase;
import com.badmintonhub.application.booking.port.in.CheckInBookingUseCase;
import com.badmintonhub.application.booking.port.in.CheckOutBookingUseCase;
import com.badmintonhub.application.booking.port.out.BookingEventPublisher;
import com.badmintonhub.application.booking.port.out.BookingRepository;
import com.badmintonhub.application.booking.result.AddBookingServiceItemResult;
import com.badmintonhub.application.booking.result.BookingStatusResult;
import com.badmintonhub.application.booking.result.CheckOutBookingResult;
import com.badmintonhub.application.bookingserviceitem.port.out.BookingServiceItemRepository;
import com.badmintonhub.application.court.port.out.CourtPricingPort;
import com.badmintonhub.application.payment.port.out.PaymentRepository;
import com.badmintonhub.application.serviceitem.port.out.ServiceItemRepository;
import com.badmintonhub.domain.booking.Booking;
import com.badmintonhub.domain.booking.BookingStatus;
import com.badmintonhub.domain.bookingserviceitem.BookingServiceItem;
import com.badmintonhub.domain.payment.Payment;
import com.badmintonhub.domain.payment.PaymentMethod;
import com.badmintonhub.domain.payment.PaymentType;
import com.badmintonhub.domain.serviceitem.ServiceItem;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Objects;

public class BookingLifecycleApplicationService implements CheckInBookingUseCase,
        AddBookingServiceItemUseCase, CheckOutBookingUseCase {

    private final BookingRepository bookingRepository;
    private final ServiceItemRepository serviceItemRepository;
    private final BookingServiceItemRepository bookingServiceItemRepository;
    private final PaymentRepository paymentRepository;
    private final CourtPricingPort courtPricingPort;
    private final BookingEventPublisher bookingEventPublisher;
    private final AuditLogPort auditLogPort;

    public BookingLifecycleApplicationService(
            final BookingRepository bookingRepository,
            final ServiceItemRepository serviceItemRepository,
            final BookingServiceItemRepository bookingServiceItemRepository,
            final PaymentRepository paymentRepository,
            final CourtPricingPort courtPricingPort,
            final BookingEventPublisher bookingEventPublisher,
            final AuditLogPort auditLogPort
    ) {
        this.bookingRepository = Objects.requireNonNull(bookingRepository);
        this.serviceItemRepository = Objects.requireNonNull(serviceItemRepository);
        this.bookingServiceItemRepository = Objects.requireNonNull(bookingServiceItemRepository);
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.courtPricingPort = Objects.requireNonNull(courtPricingPort);
        this.bookingEventPublisher = Objects.requireNonNull(bookingEventPublisher);
        this.auditLogPort = Objects.requireNonNull(auditLogPort);
    }

    @Override
    public BookingStatusResult checkIn(final CheckInBookingCommand command) {
        final Booking booking = findBooking(command.bookingId());
        booking.checkIn();
        final Booking savedBooking = bookingRepository.save(booking);
        bookingEventPublisher.publishBookingCheckedIn(savedBooking);
        auditLogPort.record(command.employeeId().value(), "BOOKING_CHECKED_IN", "Booking", savedBooking.getId().value(), "{\"status\":\"PLAYING\"}");
        return new BookingStatusResult(savedBooking.getId(), savedBooking.getBookingCode(), savedBooking.getStatus());
    }

    @Override
    public AddBookingServiceItemResult addServiceItem(final AddBookingServiceItemCommand command) {
        final Booking booking = findBooking(command.bookingId());
        final ServiceItem serviceItem = serviceItemRepository.findById(command.serviceItemId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Service item not found"));

        if (!serviceItemRepository.decreaseStockIfEnough(command.serviceItemId(), command.quantity())) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK, "Insufficient stock");
        }

        final BookingServiceItem item = BookingServiceItem.create(booking.getId(), serviceItem.id(),
                command.quantity(), serviceItem.price(), command.note());
        booking.addServiceAmount(item.lineTotal());
        final BookingServiceItem savedItem = bookingServiceItemRepository.save(item);
        final Booking savedBooking = bookingRepository.save(booking);

        bookingEventPublisher.publishServiceItemAdded(savedBooking, savedItem);
        auditLogPort.record(command.employeeId().value(), "BOOKING_SERVICE_ITEM_ADDED", "Booking", savedBooking.getId().value(), "{\"quantity\":%d}".formatted(command.quantity()));

        return new AddBookingServiceItemResult(savedBooking.getId(), savedItem.getServiceItemId(),
                savedItem.getQuantity(), savedItem.getUnitPrice(), savedItem.lineTotal(),
                savedBooking.getServiceAmount());
    }

    @Override
    public CheckOutBookingResult checkOut(final CheckOutBookingCommand command) {
        final Booking booking = findBooking(command.bookingId());
        if (booking.getStatus() != BookingStatus.PLAYING) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Only playing booking can be completed");
        }
        final Money courtAmount = calculateCourtAmount(booking, command);
        final Money overtimeAmount = Money.zero();
        final Money discountAmount = booking.getDiscountAmount();
        final Money serviceAmount = booking.getServiceAmount();

        booking.complete(command.actualEndTime(), courtAmount, overtimeAmount, serviceAmount, discountAmount);
        final Booking savedBooking = bookingRepository.save(booking);

        Payment payment = null;
        if (savedBooking.getFinalAmount().amount().signum() > 0) {
            payment = paymentRepository.save(Payment.success(savedBooking.getId(), command.employeeId(),
                    PaymentType.FINAL_PAYMENT, paymentMethod(command), savedBooking.getFinalAmount(),
                    command.transactionCode()));
            bookingEventPublisher.publishPaymentCreated(payment);
            auditLogPort.record(command.employeeId().value(), "PAYMENT_CREATED", "Payment", payment.getId().value(), "{\"type\":\"FINAL_PAYMENT\"}");
        }

        bookingEventPublisher.publishBookingCompleted(savedBooking);
        auditLogPort.record(command.employeeId().value(), "BOOKING_CHECKED_OUT", "Booking", savedBooking.getId().value(), "{\"status\":\"COMPLETED\"}");

        return new CheckOutBookingResult(savedBooking.getId(), savedBooking.getBookingCode(),
                savedBooking.getStatus(), savedBooking.getCourtAmount(), savedBooking.getOvertimeAmount(),
                savedBooking.getServiceAmount(), savedBooking.getDiscountAmount(),
                savedBooking.getDepositAmount(), savedBooking.getFinalAmount(),
                payment == null ? null : payment.getId());
    }

    private Booking findBooking(final com.badmintonhub.domain.booking.BookingId bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Booking not found"));
    }

    private Money calculateCourtAmount(final Booking booking, final CheckOutBookingCommand command) {
        final long minutes = Duration.between(booking.getTimeRange().startTime(), command.actualEndTime()).toMinutes();
        final BigDecimal hours = BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        return courtPricingPort.basePricePerHour(booking.getCourtId()).multiply(hours);
    }

    private PaymentMethod paymentMethod(final CheckOutBookingCommand command) {
        return command.paymentMethod() == null ? PaymentMethod.CASH : command.paymentMethod();
    }
}

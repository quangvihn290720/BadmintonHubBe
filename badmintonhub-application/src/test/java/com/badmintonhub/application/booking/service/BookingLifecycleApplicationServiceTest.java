package com.badmintonhub.application.booking.service;

import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.application.booking.command.AddBookingServiceItemCommand;
import com.badmintonhub.application.booking.command.CheckInBookingCommand;
import com.badmintonhub.application.booking.command.CheckOutBookingCommand;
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
import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.booking.BookingStatus;
import com.badmintonhub.domain.bookingserviceitem.BookingServiceItem;
import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.employee.EmployeeId;
import com.badmintonhub.domain.payment.Payment;
import com.badmintonhub.domain.payment.PaymentMethod;
import com.badmintonhub.domain.serviceitem.ServiceItem;
import com.badmintonhub.domain.serviceitem.ServiceItemId;
import com.badmintonhub.domain.serviceitem.ServiceItemStatus;
import com.badmintonhub.domain.serviceitem.ServiceItemType;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingLifecycleApplicationServiceTest {

    private static final BookingId BOOKING_ID = new BookingId(UUID.fromString("33333333-3333-3333-3333-333333333333"));
    private static final EmployeeId EMPLOYEE_ID = new EmployeeId(UUID.fromString("11111111-1111-1111-1111-111111111111"));
    private static final CourtId COURT_ID = new CourtId(UUID.fromString("22222222-2222-2222-2222-222222222222"));
    private static final ServiceItemId SERVICE_ITEM_ID = new ServiceItemId(UUID.fromString("44444444-4444-4444-4444-444444444444"));
    private static final TimeRange TIME_RANGE = new TimeRange(LocalDateTime.of(2026, 6, 5, 18, 0), LocalDateTime.of(2026, 6, 5, 20, 0));

    private BookingRepository bookingRepository;
    private ServiceItemRepository serviceItemRepository;
    private BookingServiceItemRepository bookingServiceItemRepository;
    private PaymentRepository paymentRepository;
    private CourtPricingPort courtPricingPort;
    private BookingLifecycleApplicationService service;

    @BeforeEach
    void setUp() {
        bookingRepository = mock(BookingRepository.class);
        serviceItemRepository = mock(ServiceItemRepository.class);
        bookingServiceItemRepository = mock(BookingServiceItemRepository.class);
        paymentRepository = mock(PaymentRepository.class);
        courtPricingPort = mock(CourtPricingPort.class);
        service = new BookingLifecycleApplicationService(
                bookingRepository,
                serviceItemRepository,
                bookingServiceItemRepository,
                paymentRepository,
                courtPricingPort,
                mock(BookingEventPublisher.class),
                mock(AuditLogPort.class)
        );
    }

    @Test
    void checkInDepositedBookingMovesToPlaying() {
        final Booking booking = depositedBooking();
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final BookingStatusResult result = service.checkIn(new CheckInBookingCommand(BOOKING_ID, EMPLOYEE_ID));

        assertEquals(BookingStatus.PLAYING, result.status());
    }

    @Test
    void checkInRejectsInvalidStatus() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(pendingBooking()));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.checkIn(new CheckInBookingCommand(BOOKING_ID, EMPLOYEE_ID)));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
    }

    @Test
    void addServiceItemDecrementsStockSavesSnapshotAndUpdatesServiceAmount() {
        final Booking booking = playingBooking();
        final ServiceItem serviceItem = new ServiceItem(SERVICE_ITEM_ID, "Water", ServiceItemType.DRINK, Money.of(BigDecimal.valueOf(10000)), 5, ServiceItemStatus.ACTIVE);
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));
        when(serviceItemRepository.findById(SERVICE_ITEM_ID)).thenReturn(Optional.of(serviceItem));
        when(serviceItemRepository.decreaseStockIfEnough(SERVICE_ITEM_ID, 2)).thenReturn(true);
        when(bookingServiceItemRepository.save(any(BookingServiceItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final AddBookingServiceItemResult result = service.addServiceItem(new AddBookingServiceItemCommand(BOOKING_ID, EMPLOYEE_ID, SERVICE_ITEM_ID, 2, "cold"));

        assertEquals(BigDecimal.valueOf(10000).setScale(2), result.unitPrice().amount());
        assertEquals(BigDecimal.valueOf(20000).setScale(2), result.lineTotal().amount());
        assertEquals(BigDecimal.valueOf(20000).setScale(2), result.updatedBookingServiceAmount().amount());
    }

    @Test
    void addServiceItemRejectsInsufficientStock() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(playingBooking()));
        when(serviceItemRepository.findById(SERVICE_ITEM_ID)).thenReturn(Optional.of(new ServiceItem(SERVICE_ITEM_ID, "Water", ServiceItemType.DRINK, Money.of(BigDecimal.TEN), 0, ServiceItemStatus.ACTIVE)));
        when(serviceItemRepository.decreaseStockIfEnough(SERVICE_ITEM_ID, 2)).thenReturn(false);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.addServiceItem(new AddBookingServiceItemCommand(BOOKING_ID, EMPLOYEE_ID, SERVICE_ITEM_ID, 2, null)));

        assertEquals(ErrorCode.INSUFFICIENT_STOCK, exception.getErrorCode());
    }

    @Test
    void checkOutCompletesPlayingBookingAndCreatesFinalPayment() {
        final Booking booking = playingBooking();
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(booking));
        when(courtPricingPort.basePricePerHour(COURT_ID)).thenReturn(Money.of(BigDecimal.valueOf(100000)));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final CheckOutBookingResult result = service.checkOut(new CheckOutBookingCommand(BOOKING_ID, EMPLOYEE_ID, LocalDateTime.of(2026, 6, 5, 20, 0), PaymentMethod.CASH, null));

        assertEquals(BookingStatus.COMPLETED, result.status());
        assertEquals(BigDecimal.valueOf(200000).setScale(2), result.courtAmount().amount());
        assertEquals(BigDecimal.valueOf(150000).setScale(2), result.finalAmount().amount());
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void checkOutRejectsInvalidStatus() {
        when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(depositedBooking()));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.checkOut(new CheckOutBookingCommand(BOOKING_ID, EMPLOYEE_ID, LocalDateTime.of(2026, 6, 5, 20, 0), PaymentMethod.CASH, null)));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
    }

    private Booking pendingBooking() {
        return Booking.restore(BOOKING_ID, "BK-1", null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, null, Money.zero(), Money.zero(), Money.zero(), Money.zero(), Money.zero(), Money.zero(), BookingStatus.PENDING_DEPOSIT, null);
    }

    private Booking depositedBooking() {
        return Booking.restore(BOOKING_ID, "BK-1", null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, null, Money.of(BigDecimal.valueOf(50000)), Money.zero(), Money.zero(), Money.zero(), Money.zero(), Money.zero(), BookingStatus.DEPOSITED, null);
    }

    private Booking playingBooking() {
        return Booking.restore(BOOKING_ID, "BK-1", null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, null, Money.of(BigDecimal.valueOf(50000)), Money.zero(), Money.zero(), Money.zero(), Money.zero(), Money.zero(), BookingStatus.PLAYING, null);
    }
}

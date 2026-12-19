package com.badmintonhub.application.customer;

import com.badmintonhub.application.customer.port.out.CustomerAccountRepository;
import com.badmintonhub.application.customer.port.out.CustomerBookingQueryPort;
import com.badmintonhub.application.customer.result.CustomerBookingResult;
import com.badmintonhub.application.customer.result.CustomerDepositResult;
import com.badmintonhub.application.customer.service.CustomerBookingApplicationService;
import com.badmintonhub.application.customer.service.OnlineDepositExpiryService;
import com.badmintonhub.application.lichdat.command.CreateLichDatCommand;
import com.badmintonhub.application.lichdat.port.in.CancelLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckInLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CreateLichDatUseCase;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.lichdat.result.CreateLichDatResult;
import com.badmintonhub.application.payment.PaymentIntentStatus;
import com.badmintonhub.application.payment.port.out.PaymentGatewayPort;
import com.badmintonhub.application.payment.result.PaymentIntentResult;
import com.badmintonhub.application.shared.DemoVulnerabilities;
import com.badmintonhub.application.shared.DomainEventPublisher;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import com.badmintonhub.domain.taikhoan.CustomerAccount;
import com.badmintonhub.domain.taikhoan.EmailAddress;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Đặt sân online phải chuyển khoản cọc: đơn giữ chỗ ở CHO_COC, số tiền do backend tính, chỉ chủ đơn xem được mã QR và
 * quá hạn thì đơn tự hủy.
 */
class CustomerOnlineDepositTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Instant NOW = Instant.parse("2026-12-11T03:00:00Z");
    private static final Duration DEPOSIT_TIMEOUT = Duration.ofMinutes(10);
    private static final Money REQUIRED_DEPOSIT = Money.of(BigDecimal.valueOf(27000));

    private final CustomerAccountRepository accounts = mock(CustomerAccountRepository.class);
    private final CustomerBookingQueryPort queries = mock(CustomerBookingQueryPort.class);
    private final LichDatRepository lichdats = mock(LichDatRepository.class);
    private final CreateLichDatUseCase createLichDat = mock(CreateLichDatUseCase.class);
    private final CancelLichDatUseCase cancel = mock(CancelLichDatUseCase.class);
    private final PaymentGatewayPort payments = mock(PaymentGatewayPort.class);
    private final Clock clock = Clock.fixed(NOW, ZONE);

    private CustomerAccount owner;
    private LichDat booking;
    private UUID bookingId;

    @BeforeEach
    void setUp() {
        owner = verifiedAccount("owner@example.com");
        when(accounts.findById(owner.getId())).thenReturn(Optional.of(owner));
        final LocalDateTime start = LocalDateTime.now(clock).plusDays(1);
        booking = LichDat.createAwaitingDeposit("LD-ONLINE", owner.getKhachHangId(), new NhanVienId(UUID.randomUUID()),
                new LoaiSanId(UUID.randomUUID()), new TimeRange(start, start.plusHours(1)));
        bookingId = booking.getId().value();
        when(lichdats.findById(new LichDatId(bookingId))).thenReturn(Optional.of(booking));
        when(lichdats.findByIdForUpdate(new LichDatId(bookingId))).thenReturn(Optional.of(booking));
    }

    @Test
    void createHoldsTheSlotAndIssuesAQrForTheServerComputedDeposit() {
        when(createLichDat.createLichDat(any())).thenReturn(new CreateLichDatResult(booking.getId(), "LD-ONLINE",
                TrangThaiLichDat.CHO_COC, Money.of(BigDecimal.valueOf(90000)), REQUIRED_DEPOSIT));
        when(queries.findOwned(owner.getKhachHangId(), bookingId)).thenReturn(Optional.of(row("CHO_COC", 0)));

        final LocalDateTime start = LocalDateTime.now(clock).plusDays(1);
        final CustomerBookingResult result =
                service(true).create(owner.getId(), UUID.randomUUID(), start, start.plusHours(1));

        final ArgumentCaptor<CreateLichDatCommand> command = ArgumentCaptor.forClass(CreateLichDatCommand.class);
        verify(createLichDat).createLichDat(command.capture());
        assertTrue(command.getValue().awaitingOnlineDeposit());
        assertEquals(Money.zero(), command.getValue().depositAmount());
        verify(payments).createIntent(bookingId, REQUIRED_DEPOSIT);
        assertEquals("CHO_COC", result.status());
        assertEquals(LocalDateTime.now(clock).plus(DEPOSIT_TIMEOUT), result.depositDueAt());
    }

    @Test
    void ownerSeesTheQrAndCanSimulateTheBankConfirmation() {
        when(queries.findOwned(owner.getKhachHangId(), bookingId)).thenReturn(Optional.of(row("CHO_COC", 0)));
        final PaymentIntentResult intent = pendingIntent();
        when(payments.findLatestByLichDat(bookingId)).thenReturn(Optional.of(intent));

        final CustomerDepositResult deposit = service(true).depositOf(owner.getId(), bookingId);
        assertEquals("PENDING", deposit.paymentStatus());
        assertEquals("MOCK-QR|demo", deposit.qrPayload());
        assertTrue(deposit.simulationAvailable());

        service(true).simulateDepositPayment(owner.getId(), bookingId);
        verify(payments).confirmIntent(intent.id(), intent.webhookSecret());
    }

    @Test
    void simulationIsRefusedWhenDisabledOrAfterTheDeadline() {
        when(queries.findOwned(owner.getKhachHangId(), bookingId)).thenReturn(Optional.of(row("CHO_COC", 0)));
        when(payments.findLatestByLichDat(bookingId)).thenReturn(Optional.of(pendingIntent()));

        assertEquals(ErrorCode.FORBIDDEN, assertThrows(BusinessException.class,
                () -> service(false).simulateDepositPayment(owner.getId(), bookingId)).getErrorCode());
        assertFalse(service(false).depositOf(owner.getId(), bookingId).simulationAvailable());

        when(queries.findOwned(owner.getKhachHangId(), bookingId)).thenReturn(Optional.of(row("CHO_COC", 11)));
        assertEquals(ErrorCode.VALIDATION_ERROR, assertThrows(BusinessException.class,
                () -> service(true).simulateDepositPayment(owner.getId(), bookingId)).getErrorCode());
        verify(payments, never()).confirmIntent(any(), any());
    }

    @Test
    void anotherCustomerCannotSeeOrPaySomeoneElsesDeposit() {
        final CustomerAccount attacker = verifiedAccount("attacker@example.com");
        when(accounts.findById(attacker.getId())).thenReturn(Optional.of(attacker));
        when(payments.findLatestByLichDat(bookingId)).thenReturn(Optional.of(pendingIntent()));

        assertEquals(ErrorCode.RESOURCE_NOT_FOUND, assertThrows(BusinessException.class,
                () -> service(true).depositOf(attacker.getId(), bookingId)).getErrorCode());
        assertEquals(ErrorCode.RESOURCE_NOT_FOUND, assertThrows(BusinessException.class,
                () -> service(true).simulateDepositPayment(attacker.getId(), bookingId)).getErrorCode());
        verify(payments, never()).confirmIntent(any(), any());
    }

    @Test
    void unpaidBookingCanBeCancelledEvenCloseToStartTime() {
        final LocalDateTime soon = LocalDateTime.now(clock).plusMinutes(30);
        final LichDat soonBooking = LichDat.createAwaitingDeposit("LD-SOON", owner.getKhachHangId(),
                new NhanVienId(UUID.randomUUID()), new LoaiSanId(UUID.randomUUID()),
                new TimeRange(soon, soon.plusHours(1)));
        final UUID soonId = soonBooking.getId().value();
        when(lichdats.findById(new LichDatId(soonId))).thenReturn(Optional.of(soonBooking));
        when(lichdats.findByIdForUpdate(new LichDatId(soonId))).thenReturn(Optional.of(soonBooking));
        when(queries.findOwned(owner.getKhachHangId(), soonId)).thenReturn(Optional.of(row("DA_HUY", 0)));

        service(true).cancelMine(owner.getId(), soonId, "doi y");

        verify(cancel).cancelLichDat(any());
    }

    @Test
    void expiryCancelsOverdueBookingsAndVoidsTheirQr() {
        final OnlineDepositExpiryService expiry = new OnlineDepositExpiryService(lichdats, cancel, payments,
                new NhanVienId(UUID.randomUUID()), DEPOSIT_TIMEOUT, clock);
        when(lichdats.findAwaitingDepositCreatedBefore(LocalDateTime.now(clock).minus(DEPOSIT_TIMEOUT)))
                .thenReturn(List.of(booking));

        assertEquals(List.of(bookingId), expiry.findOverdue());
        assertTrue(expiry.expire(bookingId));
        verify(cancel).cancelLichDat(any());
        verify(payments).expirePendingByLichDat(eq(bookingId));

        booking.confirmDeposit(REQUIRED_DEPOSIT);
        assertFalse(expiry.expire(bookingId), "a booking paid in the meantime is left alone");
    }

    @Test
    void customerCannotHoldMoreThanThreeUnpaidSlots() {
        when(queries.listByKhachHang(owner.getKhachHangId()))
                .thenReturn(List.of(row("CHO_COC", 0), row("CHO_COC", 1), row("CHO_COC", 2), row("DA_COC", 3)));
        when(createLichDat.createLichDat(any())).thenReturn(new CreateLichDatResult(booking.getId(), "LD-ONLINE",
                TrangThaiLichDat.CHO_COC, Money.of(BigDecimal.valueOf(90000)), REQUIRED_DEPOSIT));
        when(queries.findOwned(owner.getKhachHangId(), bookingId)).thenReturn(Optional.of(row("CHO_COC", 0)));
        final LocalDateTime start = LocalDateTime.now(clock).plusDays(1);

        assertEquals(ErrorCode.VALIDATION_ERROR, assertThrows(BusinessException.class,
                () -> service(true).create(owner.getId(), UUID.randomUUID(), start, start.plusHours(1)))
                .getErrorCode());
        verify(createLichDat, never()).createLichDat(any());
    }

    private CustomerBookingApplicationService service(final boolean simulationEnabled) {
        return new CustomerBookingApplicationService(accounts, queries, lichdats, createLichDat, cancel,
                mock(CheckInLichDatUseCase.class), DomainEventPublisher.noop(), new NhanVienId(UUID.randomUUID()),
                Duration.ofHours(2), Duration.ofMinutes(30), Duration.ofMinutes(15), clock, DemoVulnerabilities.NONE,
                payments, DEPOSIT_TIMEOUT, simulationEnabled);
    }

    private CustomerBookingResult row(final String status, final int createdMinutesAgo) {
        return new CustomerBookingResult(bookingId, booking.getLichDatCode(), booking.getLoaiSanId().value(),
                "COURT-01", booking.getTimeRange().startTime(), booking.getTimeRange().endTime(), status,
                BigDecimal.ZERO, BigDecimal.ZERO, null, LocalDateTime.now(clock).minusMinutes(createdMinutesAgo), null);
    }

    private PaymentIntentResult pendingIntent() {
        return new PaymentIntentResult(UUID.randomUUID(), bookingId, REQUIRED_DEPOSIT.amount(),
                PaymentIntentStatus.PENDING, "MOCK-QR|demo", "secret-123", LocalDateTime.now(clock), null);
    }

    private static CustomerAccount verifiedAccount(final String email) {
        final CustomerAccount account = CustomerAccount.register(new KhachHangId(UUID.randomUUID()),
                new EmailAddress(email), "Khach", "hash");
        account.verifyEmail(Instant.now());
        return account;
    }
}

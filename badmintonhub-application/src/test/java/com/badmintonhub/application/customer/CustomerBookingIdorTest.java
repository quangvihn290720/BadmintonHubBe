package com.badmintonhub.application.customer;

import com.badmintonhub.application.customer.port.out.CustomerAccountRepository;
import com.badmintonhub.application.customer.port.out.CustomerBookingQueryPort;
import com.badmintonhub.application.customer.result.CustomerBookingResult;
import com.badmintonhub.application.customer.service.CustomerBookingApplicationService;
import com.badmintonhub.application.lichdat.port.in.CancelLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckInLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CreateLichDatUseCase;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.shared.DemoVulnerabilities;
import com.badmintonhub.application.shared.DomainEventPublisher;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.TimeRange;
import com.badmintonhub.domain.taikhoan.CustomerAccount;
import com.badmintonhub.domain.taikhoan.EmailAddress;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerBookingIdorTest {

    private final CustomerAccountRepository accounts = mock(CustomerAccountRepository.class);
    private final CustomerBookingQueryPort queries = mock(CustomerBookingQueryPort.class);
    private final LichDatRepository lichdats = mock(LichDatRepository.class);
    private final CancelLichDatUseCase cancel = mock(CancelLichDatUseCase.class);
    private final CheckInLichDatUseCase checkIn = mock(CheckInLichDatUseCase.class);

    private final CustomerBookingApplicationService service =
            new CustomerBookingApplicationService(accounts,
                    queries,
                    lichdats,
                    mock(CreateLichDatUseCase.class),
                    cancel,
                    checkIn,
                    DomainEventPublisher.noop(),
                    new NhanVienId(UUID.randomUUID()),
                    Duration.ofHours(2),
                    Duration.ofMinutes(30),
                    Duration.ofMinutes(15),
                    Clock.systemDefaultZone());

    private CustomerAccount verifiedAccount() {
        final CustomerAccount account = CustomerAccount.register(new KhachHangId(UUID.randomUUID()),
                new EmailAddress("b@example.com"), "Khach B", "hash");
        account.verifyEmail(Instant.now());
        return account;
    }

    @Test
    void otherCustomerCannotReadCancelOrCheckIn() {
        final CustomerAccount attacker = verifiedAccount();
        when(accounts.findById(attacker.getId())).thenReturn(Optional.of(attacker));

        final LocalDateTime start = LocalDateTime.now().plusDays(1);
        final LichDat victimBooking =
                LichDat.create("LD-VICTIM", new KhachHangId(UUID.randomUUID()), new NhanVienId(UUID.randomUUID()),
                        new LoaiSanId(UUID.randomUUID()), new TimeRange(start, start.plusHours(1)));
        final UUID id = victimBooking.getId().value();
        when(lichdats.findById(new LichDatId(id))).thenReturn(Optional.of(victimBooking));
        when(lichdats.findByIdForUpdate(new LichDatId(id))).thenReturn(Optional.of(victimBooking));
        when(queries.findOwned(any(), any())).thenReturn(Optional.empty());

        assertEquals(ErrorCode.RESOURCE_NOT_FOUND,
                assertThrows(BusinessException.class, () -> service.getMine(attacker.getId(), id)).getErrorCode());
        assertEquals(ErrorCode.RESOURCE_NOT_FOUND,
                assertThrows(BusinessException.class,
                        () -> service.cancelMine(attacker.getId(), id, "x")).getErrorCode());
        assertEquals(ErrorCode.RESOURCE_NOT_FOUND,
                assertThrows(BusinessException.class, () -> service.checkInMine(attacker.getId(), id)).getErrorCode());
        verify(cancel, never()).cancelLichDat(any());
        verify(checkIn, never()).checkIn(any());
    }

    @Test
    void demoStackWithIdorLetsAnotherCustomerReadAndCancel() {
        final CustomerBookingApplicationService vulnerable =
                new CustomerBookingApplicationService(accounts,
                        queries,
                        lichdats,
                        mock(CreateLichDatUseCase.class),
                        cancel,
                        checkIn,
                        DomainEventPublisher.noop(),
                        new NhanVienId(UUID.randomUUID()),
                        Duration.ofHours(2),
                        Duration.ofMinutes(30),
                        Duration.ofMinutes(15),
                        Clock.systemDefaultZone(),
                        new DemoVulnerabilities(false, false, false, true, false, false, false));
        final CustomerAccount attacker = verifiedAccount();
        when(accounts.findById(attacker.getId())).thenReturn(Optional.of(attacker));
        final KhachHangId victim = new KhachHangId(UUID.randomUUID());
        final LocalDateTime start = LocalDateTime.now().plusDays(1);
        final LichDat victimBooking = LichDat.create("LD-VICTIM", victim, new NhanVienId(UUID.randomUUID()),
                new LoaiSanId(UUID.randomUUID()), new TimeRange(start, start.plusHours(1)));
        final UUID id = victimBooking.getId().value();
        when(lichdats.findById(new LichDatId(id))).thenReturn(Optional.of(victimBooking));
        when(lichdats.findByIdForUpdate(new LichDatId(id))).thenReturn(Optional.of(victimBooking));
        final CustomerBookingResult victimView = mock(CustomerBookingResult.class);
        when(queries.findOwned(victim, id)).thenReturn(Optional.of(victimView));

        assertEquals(victimView, vulnerable.getMine(attacker.getId(), id));
        vulnerable.cancelMine(attacker.getId(), id, "x");
        verify(cancel).cancelLichDat(any());
    }

    @Test
    void unverifiedAccountIsRejected() {
        final CustomerAccount account = CustomerAccount.register(new KhachHangId(UUID.randomUUID()),
                new EmailAddress("c@example.com"),
                "Khach C",
                "hash");
        when(accounts.findById(account.getId())).thenReturn(Optional.of(account));
        assertEquals(ErrorCode.UNAUTHORIZED,
                assertThrows(BusinessException.class, () -> service.listMine(account.getId())).getErrorCode());
    }
}

package com.badmintonhub.application.lichdat.service;

import com.badmintonhub.application.khachhang.port.out.KhachHangStatusPort;
import com.badmintonhub.application.khunggio.port.out.KhungGioPricingPort;
import com.badmintonhub.application.lichdat.command.CreateLichDatCommand;
import com.badmintonhub.application.thanhtoan.port.out.ThanhToanRepository;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.application.lichdat.port.out.*;
import com.badmintonhub.application.lichdat.result.CreateLichDatResult;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.thanhtoan.ThanhToan;
import com.badmintonhub.domain.thanhtoan.LoaiGiaoDich;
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

class LichDatApplicationServiceTest {

    private static final String BOOKING_CODE = "BK-20260605-000001";

    private static final LoaiSanId COURT_ID = new LoaiSanId(UUID.fromString("22222222-2222-2222-2222-222222222222"));

    private static final NhanVienId EMPLOYEE_ID =
            new NhanVienId(UUID.fromString("11111111-1111-1111-1111-111111111111"));

    private static final TimeRange TIME_RANGE =
            new TimeRange(LocalDateTime.of(2026, 6, 5, 18, 0), LocalDateTime.of(2026, 6, 5, 20, 0));

    private LichDatRepository lichdatRepository;
    private LoaiSanAvailabilityPort loaisanAvailabilityPort;
    private LichDatCodeGenerator lichdatCodeGenerator;
    private LichDatSlotLockPort lichdatSlotLockPort;
    private LichDatEventPublisher lichdatEventPublisher;
    private ThanhToanRepository thanhtoanRepository;
    private com.badmintonhub.application.notification.port.out.NotificationPort notificationPort;
    private KhachHangStatusPort khachhangStatusPort;
    private LichDatPricingCalculator pricingCalculator;
    private LichDatApplicationService service;

    @BeforeEach
    void setUp() {
        lichdatRepository = mock(LichDatRepository.class);
        loaisanAvailabilityPort = mock(LoaiSanAvailabilityPort.class);
        lichdatCodeGenerator = mock(LichDatCodeGenerator.class);
        lichdatSlotLockPort = mock(LichDatSlotLockPort.class);
        lichdatEventPublisher = mock(LichDatEventPublisher.class);
        thanhtoanRepository = mock(ThanhToanRepository.class);
        notificationPort = mock(com.badmintonhub.application.notification.port.out.NotificationPort.class);
        khachhangStatusPort = mock(KhachHangStatusPort.class);
        pricingCalculator = mock(LichDatPricingCalculator.class);

        when(pricingCalculator.resolveKhungGioForCreate(any())).thenReturn(new KhungGioPricingPort.KhungGioSnapshot(null,
                BigDecimal.ONE));

        service = new LichDatApplicationService(lichdatRepository,
                loaisanAvailabilityPort,
                lichdatCodeGenerator,
                lichdatSlotLockPort,
                lichdatEventPublisher,
                thanhtoanRepository,
                notificationPort,
                khachhangStatusPort,
                pricingCalculator);
    }

    @Test
    void createLichDatShouldCreatePendingLichDatWhenNoDepositProvided() {
        when(loaisanAvailabilityPort.isLoaiSanAvailable(COURT_ID)).thenReturn(true);
        when(lichdatSlotLockPort.acquire(COURT_ID, TIME_RANGE)).thenReturn(true);
        when(lichdatRepository.existsOverlappingLichDat(COURT_ID, TIME_RANGE)).thenReturn(false);
        when(lichdatCodeGenerator.generate()).thenReturn(BOOKING_CODE);
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final CreateLichDatCommand command =
                new CreateLichDatCommand(null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, Money.zero());

        final CreateLichDatResult result = service.createLichDat(command);

        assertNotNull(result.lichdatId());
        assertEquals(BOOKING_CODE, result.lichdatCode());
        assertEquals(TrangThaiLichDat.DA_COC, result.status());

        verify(lichdatRepository).save(any(LichDat.class));
        verify(thanhtoanRepository, never()).save(any());
        verify(lichdatEventPublisher).publishLichDatCreated(any(LichDat.class));
        verify(lichdatSlotLockPort).release(COURT_ID, TIME_RANGE);
    }

    @Test
    void createLichDatShouldCreateDepositedLichDatWhenDepositProvided() {
        when(loaisanAvailabilityPort.isLoaiSanAvailable(COURT_ID)).thenReturn(true);
        when(lichdatSlotLockPort.acquire(COURT_ID, TIME_RANGE)).thenReturn(true);
        when(lichdatRepository.existsOverlappingLichDat(COURT_ID, TIME_RANGE)).thenReturn(false);
        when(lichdatCodeGenerator.generate()).thenReturn(BOOKING_CODE);
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(thanhtoanRepository.save(any(ThanhToan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final CreateLichDatCommand command =
                new CreateLichDatCommand(null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, Money.of(BigDecimal.valueOf(50000)));

        final CreateLichDatResult result = service.createLichDat(command);

        assertNotNull(result.lichdatId());
        assertEquals(BOOKING_CODE, result.lichdatCode());
        assertEquals(TrangThaiLichDat.DA_COC, result.status());

        verify(lichdatRepository).save(any(LichDat.class));
        verify(thanhtoanRepository).save(org.mockito.ArgumentMatchers.argThat(thanhtoan -> thanhtoan.getType()
                == LoaiGiaoDich.DAT_COC));
        verify(lichdatEventPublisher).publishLichDatCreated(any(LichDat.class));
        verify(lichdatSlotLockPort).release(COURT_ID, TIME_RANGE);
    }

    @Test
    void createLichDatShouldRejectWhenLoaiSanUnavailable() {
        when(loaisanAvailabilityPort.isLoaiSanAvailable(COURT_ID)).thenReturn(false);

        final CreateLichDatCommand command =
                new CreateLichDatCommand(null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, Money.zero());

        final BusinessException exception = assertThrows(BusinessException.class, () -> service.createLichDat(command));

        assertEquals(ErrorCode.COURT_UNSAN_SONG, exception.getErrorCode());

        verify(lichdatSlotLockPort, never()).acquire(any(), any());
        verify(lichdatRepository, never()).save(any());
        verify(lichdatEventPublisher, never()).publishLichDatCreated(any());
    }

    @Test
    void createLichDatShouldRejectWhenSlotCannotBeLocked() {
        when(loaisanAvailabilityPort.isLoaiSanAvailable(COURT_ID)).thenReturn(true);
        when(lichdatSlotLockPort.acquire(COURT_ID, TIME_RANGE)).thenReturn(false);

        final CreateLichDatCommand command =
                new CreateLichDatCommand(null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, Money.zero());

        final BusinessException exception = assertThrows(BusinessException.class, () -> service.createLichDat(command));

        assertEquals(ErrorCode.BOOKING_TIME_CONFLICT, exception.getErrorCode());

        verify(lichdatRepository, never()).save(any());
        verify(lichdatEventPublisher, never()).publishLichDatCreated(any());
        verify(lichdatSlotLockPort, never()).release(COURT_ID, TIME_RANGE);
    }

    @Test
    void createLichDatShouldRejectWhenOverlappingLichDatExists() {
        when(loaisanAvailabilityPort.isLoaiSanAvailable(COURT_ID)).thenReturn(true);
        when(lichdatSlotLockPort.acquire(COURT_ID, TIME_RANGE)).thenReturn(true);
        when(lichdatRepository.existsOverlappingLichDat(COURT_ID, TIME_RANGE)).thenReturn(true);

        final CreateLichDatCommand command =
                new CreateLichDatCommand(null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, Money.zero());

        final BusinessException exception = assertThrows(BusinessException.class, () -> service.createLichDat(command));

        assertEquals(ErrorCode.BOOKING_TIME_CONFLICT, exception.getErrorCode());

        verify(lichdatRepository, never()).save(any());
        verify(lichdatEventPublisher, never()).publishLichDatCreated(any());
        verify(lichdatSlotLockPort).release(COURT_ID, TIME_RANGE);
    }

    @Test
    void createLichDatShouldRejectBlacklistedKhachHang() {
        final KhachHangId khachhangId = new KhachHangId(UUID.fromString("55555555-5555-5555-5555-555555555555"));
        when(loaisanAvailabilityPort.isLoaiSanAvailable(COURT_ID)).thenReturn(true);
        when(khachhangStatusPort.findStatusById(khachhangId)).thenReturn(java.util.Optional.of("BLACKLIST"));

        final CreateLichDatCommand command =
                new CreateLichDatCommand(khachhangId, EMPLOYEE_ID, COURT_ID, TIME_RANGE, Money.zero());

        final BusinessException exception = assertThrows(BusinessException.class, () -> service.createLichDat(command));

        assertEquals(ErrorCode.CUSTOMER_BLACKLIST, exception.getErrorCode());
        verify(lichdatSlotLockPort, never()).acquire(any(), any());
    }

    @Test
    void createLichDatShouldReleaseSlotWhenSaveFails() {
        when(loaisanAvailabilityPort.isLoaiSanAvailable(COURT_ID)).thenReturn(true);
        when(lichdatSlotLockPort.acquire(COURT_ID, TIME_RANGE)).thenReturn(true);
        when(lichdatRepository.existsOverlappingLichDat(COURT_ID, TIME_RANGE)).thenReturn(false);
        when(lichdatCodeGenerator.generate()).thenReturn(BOOKING_CODE);
        when(lichdatRepository.save(any(LichDat.class))).thenThrow(new RuntimeException("Database error"));

        final CreateLichDatCommand command =
                new CreateLichDatCommand(null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, Money.zero());

        assertThrows(RuntimeException.class, () -> service.createLichDat(command));

        verify(lichdatSlotLockPort).release(COURT_ID, TIME_RANGE);
        verify(lichdatEventPublisher, never()).publishLichDatCreated(any());
    }
}



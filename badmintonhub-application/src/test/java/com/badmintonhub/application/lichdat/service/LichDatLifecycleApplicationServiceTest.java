package com.badmintonhub.application.lichdat.service;

import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.application.khachhang.port.out.KhachHangVipRepository;
import com.badmintonhub.application.lichdat.command.AddChiTietDichVuCommand;
import com.badmintonhub.application.lichdat.command.CheckInLichDatCommand;
import com.badmintonhub.application.lichdat.command.CheckOutLichDatCommand;
import com.badmintonhub.application.lichdat.port.out.LichDatEventPublisher;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.lichdat.result.AddChiTietDichVuResult;
import com.badmintonhub.application.lichdat.result.TrangThaiLichDatResult;
import com.badmintonhub.application.lichdat.result.CheckOutLichDatResult;
import com.badmintonhub.application.chitietdichvu.port.out.ChiTietDichVuRepository;
import com.badmintonhub.application.thanhtoan.port.out.ThanhToanRepository;
import com.badmintonhub.application.dichvu.port.out.DichVuRepository;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.chitietdichvu.ChiTietDichVu;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.thanhtoan.ThanhToan;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;
import com.badmintonhub.domain.dichvu.DichVu;
import com.badmintonhub.domain.dichvu.DichVuId;
import com.badmintonhub.domain.dichvu.TrangThaiDichVu;
import com.badmintonhub.domain.dichvu.LoaiDichVu;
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
import com.badmintonhub.domain.khachhang.KhachHangId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LichDatLifecycleApplicationServiceTest {

    private static final LichDatId BOOKING_ID = new LichDatId(UUID.fromString("33333333-3333-3333-3333-333333333333"));
    private static final NhanVienId EMPLOYEE_ID =
            new NhanVienId(UUID.fromString("11111111-1111-1111-1111-111111111111"));
    private static final LoaiSanId COURT_ID = new LoaiSanId(UUID.fromString("22222222-2222-2222-2222-222222222222"));
    private static final DichVuId SERVICE_ITEM_ID =
            new DichVuId(UUID.fromString("44444444-4444-4444-4444-444444444444"));
    private static final TimeRange TIME_RANGE =
            new TimeRange(LocalDateTime.of(2026, 6, 5, 18, 0), LocalDateTime.of(2026, 6, 5, 20, 0));

    private LichDatRepository lichdatRepository;
    private DichVuRepository dichVuRepository;
    private ChiTietDichVuRepository chiTietDichVuRepository;
    private ThanhToanRepository thanhtoanRepository;
    private LichDatPricingCalculator pricingCalculator;
    private KhachHangVipRepository khachhangVipRepository;
    private LichDatLifecycleApplicationService service;

    @BeforeEach
    void setUp() {
        lichdatRepository = mock(LichDatRepository.class);
        dichVuRepository = mock(DichVuRepository.class);
        chiTietDichVuRepository = mock(ChiTietDichVuRepository.class);
        thanhtoanRepository = mock(ThanhToanRepository.class);
        pricingCalculator = mock(LichDatPricingCalculator.class);
        khachhangVipRepository = mock(KhachHangVipRepository.class);
        service = new LichDatLifecycleApplicationService(
                lichdatRepository,
                dichVuRepository,
                chiTietDichVuRepository,
                thanhtoanRepository,
                pricingCalculator,
                mock(LichDatEventPublisher.class),
                mock(AuditLogPort.class),
                mock(com.badmintonhub.application.notification.port.out.NotificationPort.class),
                khachhangVipRepository
        );
    }

    @Test
    void checkInDepositedLichDatMovesToPlaying() {
        final LichDat lichdat = depositedLichDat();
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(lichdat));
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final TrangThaiLichDatResult result = service.checkIn(new CheckInLichDatCommand(BOOKING_ID, EMPLOYEE_ID));

        assertEquals(TrangThaiLichDat.DANG_CHOI, result.status());
    }

    @Test
    void checkInRejectsInvalidStatus() {
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(cancelledLichDat()));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.checkIn(new CheckInLichDatCommand(BOOKING_ID, EMPLOYEE_ID)));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
    }

    @Test
    void addDichVuDecrementsStockSavesSnapshotAndUpdatesServiceAmount() {
        final LichDat lichdat = playingLichDat();
        final DichVu dichVu = new DichVu(SERVICE_ITEM_ID,
                "Water",
                LoaiDichVu.NUOC,
                Money.of(BigDecimal.valueOf(10000)),
                5,
                TrangThaiDichVu.ACTIVE);
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(lichdat));
        when(dichVuRepository.findById(SERVICE_ITEM_ID)).thenReturn(Optional.of(dichVu));
        when(dichVuRepository.decreaseStockIfEnough(SERVICE_ITEM_ID, 2)).thenReturn(true);
        when(chiTietDichVuRepository.save(any(ChiTietDichVu.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final AddChiTietDichVuResult result =
                service.addDichVu(new AddChiTietDichVuCommand(BOOKING_ID, EMPLOYEE_ID, SERVICE_ITEM_ID, 2, "cold"));

        assertEquals(BigDecimal.valueOf(10000).setScale(2), result.unitPrice().amount());
        assertEquals(BigDecimal.valueOf(20000).setScale(2), result.lineTotal().amount());
        assertEquals(BigDecimal.valueOf(20000).setScale(2), result.updatedLichDatServiceAmount().amount());
    }

    @Test
    void addDichVuRejectsInsufficientStock() {
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(playingLichDat()));
        when(dichVuRepository.findById(SERVICE_ITEM_ID)).thenReturn(Optional.of(new DichVu(SERVICE_ITEM_ID,
                "Water",
                LoaiDichVu.NUOC,
                Money.of(BigDecimal.TEN),
                0,
                TrangThaiDichVu.ACTIVE)));
        when(dichVuRepository.decreaseStockIfEnough(SERVICE_ITEM_ID, 2)).thenReturn(false);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.addDichVu(new AddChiTietDichVuCommand(BOOKING_ID,
                        EMPLOYEE_ID,
                        SERVICE_ITEM_ID,
                        2,
                        null)));

        assertEquals(ErrorCode.INSUFFICIENT_STOCK, exception.getErrorCode());
    }

    @Test
    void checkOutCompletesPlayingLichDatAndCreatesFinalThanhToan() {
        final LichDat lichdat = playingLichDat();
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(lichdat));
        when(pricingCalculator.calculateLoaiSanAmount(any(LichDat.class),
                any(LocalDateTime.class))).thenReturn(Money.of(BigDecimal.valueOf(200000)));
        when(pricingCalculator.calculateOvertimeAmount(any(LichDat.class),
                any(LocalDateTime.class))).thenReturn(Money.zero());
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(thanhtoanRepository.save(any(ThanhToan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final CheckOutLichDatResult result = service.checkOut(new CheckOutLichDatCommand(BOOKING_ID,
                EMPLOYEE_ID,
                LocalDateTime.of(2026, 6, 5, 20, 0),
                PhuongThuc.TIEN_MAT,
                null,
                Money.zero()));

        assertEquals(TrangThaiLichDat.HOAN_THANH, result.status());
        assertEquals(BigDecimal.valueOf(200000).setScale(2), result.loaisanAmount().amount());
        assertEquals(BigDecimal.valueOf(150000).setScale(2), result.finalAmount().amount());
        verify(thanhtoanRepository).save(any(ThanhToan.class));
    }

    @Test
    void checkOutRejectsInvalidStatus() {
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(depositedLichDat()));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.checkOut(new CheckOutLichDatCommand(BOOKING_ID,
                        EMPLOYEE_ID,
                        LocalDateTime.of(2026, 6, 5, 20, 0),
                        PhuongThuc.TIEN_MAT,
                        null,
                        Money.zero())));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
    }

    @Test
    void checkOutWithOvertimeIncludesOvertimeInFinalAmount() {
        final LichDat lichdat = playingLichDat();
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(lichdat));
        when(pricingCalculator.calculateLoaiSanAmount(any(LichDat.class),
                any(LocalDateTime.class))).thenReturn(Money.of(BigDecimal.valueOf(200000)));
        when(pricingCalculator.calculateOvertimeAmount(any(LichDat.class),
                any(LocalDateTime.class))).thenReturn(Money.of(BigDecimal.valueOf(50000)));
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(thanhtoanRepository.save(any(ThanhToan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final CheckOutLichDatResult result = service.checkOut(new CheckOutLichDatCommand(
                BOOKING_ID, EMPLOYEE_ID, LocalDateTime.of(2026, 6, 5, 20, 30), PhuongThuc.TIEN_MAT, null,
                Money.of(BigDecimal.valueOf(50000))));

        assertEquals(BigDecimal.valueOf(50000).setScale(2), result.overtimeAmount().amount());
        assertEquals(BigDecimal.valueOf(200000).setScale(2), result.loaisanAmount().amount());
        assertEquals(BigDecimal.valueOf(200000).setScale(2), result.finalAmount().amount());
    }

    @Test
    void checkOutOnCompletedLichDatIsIdempotent() {
        final LichDat completed = LichDat.restore(BOOKING_ID, "BK-1", null, EMPLOYEE_ID, COURT_ID, TIME_RANGE,
                LocalDateTime.of(2026, 6, 5, 20, 0), Money.of(BigDecimal.valueOf(50000)),
                Money.of(BigDecimal.valueOf(200000)), Money.zero(), Money.zero(), Money.zero(),
                Money.of(BigDecimal.valueOf(150000)), TrangThaiLichDat.HOAN_THANH, null);
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(completed));

        final CheckOutLichDatResult result = service.checkOut(new CheckOutLichDatCommand(
                BOOKING_ID, EMPLOYEE_ID, LocalDateTime.of(2026, 6, 5, 20, 0), PhuongThuc.TIEN_MAT, null, Money.zero()));

        assertEquals(TrangThaiLichDat.HOAN_THANH, result.status());
        verify(thanhtoanRepository, never()).save(any(ThanhToan.class));
    }

    @Test
    void checkOutAccumulatesWhatTheCustomerActuallyPaid() {
        final KhachHangId khachhangId = new KhachHangId(UUID.randomUUID());
        final LichDat lichdat = LichDat.restore(BOOKING_ID, "BK-1", khachhangId, EMPLOYEE_ID, COURT_ID, TIME_RANGE,
                null, Money.of(BigDecimal.valueOf(50000)), Money.zero(), Money.zero(),
                Money.of(BigDecimal.valueOf(30000)), Money.of(BigDecimal.valueOf(20000)), Money.zero(),
                TrangThaiLichDat.DANG_CHOI, null);
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(lichdat));
        when(pricingCalculator.calculateLoaiSanAmount(any(LichDat.class),
                any(LocalDateTime.class))).thenReturn(Money.of(BigDecimal.valueOf(200000)));
        when(pricingCalculator.calculateOvertimeAmount(any(LichDat.class),
                any(LocalDateTime.class))).thenReturn(Money.zero());
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(thanhtoanRepository.save(any(ThanhToan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.checkOut(new CheckOutLichDatCommand(BOOKING_ID, EMPLOYEE_ID, LocalDateTime.of(2026, 6, 5, 20, 0),
                PhuongThuc.TIEN_MAT, null, Money.zero()));

        // Sân 200.000 + dịch vụ 30.000 - giảm giá 20.000; tiền cọc đã nằm trong đó, không cộng thêm.
        verify(khachhangVipRepository).accumulateAfterCheckout(khachhangId, Money.of(BigDecimal.valueOf(210000)));
    }

    @Test
    void checkOutRejectsEndTimeNotAfterStartTime() {
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(playingLichDat()));
        when(pricingCalculator.calculateLoaiSanAmount(any(LichDat.class),
                any(LocalDateTime.class))).thenReturn(Money.zero());
        when(pricingCalculator.calculateOvertimeAmount(any(LichDat.class),
                any(LocalDateTime.class))).thenReturn(Money.zero());
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.checkOut(new CheckOutLichDatCommand(BOOKING_ID, EMPLOYEE_ID, TIME_RANGE.startTime(),
                        PhuongThuc.TIEN_MAT, null, Money.zero())));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
        verify(lichdatRepository, never()).save(any(LichDat.class));
    }

    private LichDat depositedLichDat() {
        return LichDat.restore(BOOKING_ID,
                "BK-1",
                null,
                EMPLOYEE_ID,
                COURT_ID,
                TIME_RANGE,
                null,
                Money.of(BigDecimal.valueOf(50000)),
                Money.zero(),
                Money.zero(),
                Money.zero(),
                Money.zero(),
                Money.zero(),
                TrangThaiLichDat.DA_COC,
                null);
    }

    private LichDat playingLichDat() {
        return LichDat.restore(BOOKING_ID,
                "BK-1",
                null,
                EMPLOYEE_ID,
                COURT_ID,
                TIME_RANGE,
                null,
                Money.of(BigDecimal.valueOf(50000)),
                Money.zero(),
                Money.zero(),
                Money.zero(),
                Money.zero(),
                Money.zero(),
                TrangThaiLichDat.DANG_CHOI,
                null);
    }

    private LichDat cancelledLichDat() {
        return LichDat.restore(BOOKING_ID,
                "BK-1",
                null,
                EMPLOYEE_ID,
                COURT_ID,
                TIME_RANGE,
                null,
                Money.of(BigDecimal.valueOf(50000)),
                Money.zero(),
                Money.zero(),
                Money.zero(),
                Money.zero(),
                Money.zero(),
                TrangThaiLichDat.DA_HUY,
                "cancelled");
    }
}

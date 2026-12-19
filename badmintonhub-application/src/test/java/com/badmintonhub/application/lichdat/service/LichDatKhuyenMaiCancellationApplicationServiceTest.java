package com.badmintonhub.application.lichdat.service;

import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.application.lichdat.command.ApplyKhuyenMaiCommand;
import com.badmintonhub.application.lichdat.command.CancelLichDatCommand;
import com.badmintonhub.application.lichdat.port.out.LichDatEventPublisher;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.lichdat.result.ApplyKhuyenMaiResult;
import com.badmintonhub.application.lichdat.result.CancelLichDatResult;
import com.badmintonhub.application.loaisan.port.out.LoaiSanPricingPort;
import com.badmintonhub.application.thanhtoan.port.out.ThanhToanRepository;
import com.badmintonhub.application.khuyenmai.port.out.KhuyenMaiRepository;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.thanhtoan.ThanhToan;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;
import com.badmintonhub.domain.thanhtoan.LoaiGiaoDich;
import com.badmintonhub.domain.khuyenmai.LoaiGiamGia;
import com.badmintonhub.domain.khuyenmai.KhuyenMai;
import com.badmintonhub.domain.khuyenmai.KhuyenMaiId;
import com.badmintonhub.domain.khuyenmai.TrangThaiKhuyenMai;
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

class LichDatKhuyenMaiCancellationApplicationServiceTest {

    private static final LichDatId BOOKING_ID = new LichDatId(UUID.fromString("33333333-3333-3333-3333-333333333333"));
    private static final KhuyenMaiId PROMOTION_ID =
            new KhuyenMaiId(UUID.fromString("66666666-6666-6666-6666-666666666666"));
    private static final NhanVienId EMPLOYEE_ID =
            new NhanVienId(UUID.fromString("11111111-1111-1111-1111-111111111111"));
    private static final LoaiSanId COURT_ID = new LoaiSanId(UUID.fromString("22222222-2222-2222-2222-222222222222"));
    private static final TimeRange TIME_RANGE =
            new TimeRange(LocalDateTime.of(2026, 6, 5, 18, 0), LocalDateTime.of(2026, 6, 5, 20, 0));

    private LichDatRepository lichdatRepository;
    private KhuyenMaiRepository khuyenmaiRepository;
    private ThanhToanRepository thanhtoanRepository;
    private LoaiSanPricingPort loaisanPricingPort;
    private LichDatKhuyenMaiCancellationApplicationService service;

    @BeforeEach
    void setUp() {
        lichdatRepository = mock(LichDatRepository.class);
        khuyenmaiRepository = mock(KhuyenMaiRepository.class);
        thanhtoanRepository = mock(ThanhToanRepository.class);
        loaisanPricingPort = mock(LoaiSanPricingPort.class);
        service = new LichDatKhuyenMaiCancellationApplicationService(
                lichdatRepository,
                khuyenmaiRepository,
                thanhtoanRepository,
                loaisanPricingPort,
                mock(LichDatEventPublisher.class),
                mock(AuditLogPort.class),
                mock(com.badmintonhub.application.notification.port.out.NotificationPort.class)
        );
    }

    @Test
    void applyFixedKhuyenMaiStoresDiscountAndConsumesKhuyenMaiAtomically() {
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(playingLichDat()));
        when(khuyenmaiRepository.findByCode("SAVE50")).thenReturn(Optional.of(activeKhuyenMai(LoaiGiamGia.FIXED_AMOUNT,
                BigDecimal.valueOf(50000))));
        when(khuyenmaiRepository.consumeIfAvailable(PROMOTION_ID)).thenReturn(true);
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final ApplyKhuyenMaiResult result =
                service.applyKhuyenMai(new ApplyKhuyenMaiCommand(BOOKING_ID, EMPLOYEE_ID, "SAVE50"));

        assertEquals("SAVE50", result.khuyenmaiCode());
        assertEquals(BigDecimal.valueOf(50000).setScale(2), result.discountAmount().amount());
        assertEquals(TrangThaiLichDat.DANG_CHOI, result.status());
        verify(khuyenmaiRepository).consumeIfAvailable(PROMOTION_ID);
        verify(lichdatRepository).save(argThat(lichdat -> lichdat.getKhuyenMaiId().equals(PROMOTION_ID)));
    }

    @Test
    void applyPercentageKhuyenMaiCalculatesDiscountFromPayableAmount() {
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(playingLichDat()));
        when(khuyenmaiRepository.findByCode("TEN")).thenReturn(Optional.of(activeKhuyenMai(LoaiGiamGia.PERCENT,
                BigDecimal.TEN)));
        when(khuyenmaiRepository.consumeIfAvailable(PROMOTION_ID)).thenReturn(true);
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final ApplyKhuyenMaiResult result =
                service.applyKhuyenMai(new ApplyKhuyenMaiCommand(BOOKING_ID, EMPLOYEE_ID, "TEN"));

        assertEquals(BigDecimal.valueOf(15000).setScale(2), result.discountAmount().amount());
    }

    @Test
    void applyKhuyenMaiToDepositedLichDatUsesScheduledLoaiSanAmount() {
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(depositedLichDat()));
        when(khuyenmaiRepository.findByCode("TEN")).thenReturn(Optional.of(activeKhuyenMai(LoaiGiamGia.PERCENT,
                BigDecimal.TEN)));
        when(khuyenmaiRepository.consumeIfAvailable(PROMOTION_ID)).thenReturn(true);
        when(loaisanPricingPort.basePricePerHour(COURT_ID)).thenReturn(Money.of(BigDecimal.valueOf(100000)));
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final ApplyKhuyenMaiResult result =
                service.applyKhuyenMai(new ApplyKhuyenMaiCommand(BOOKING_ID, EMPLOYEE_ID, "TEN"));

        assertEquals(BigDecimal.valueOf(15000).setScale(2), result.discountAmount().amount());
    }

    @Test
    void applyKhuyenMaiRejectsUnavailableKhuyenMaiWhenAtomicConsumeFails() {
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(playingLichDat()));
        when(khuyenmaiRepository.findByCode("SAVE50")).thenReturn(Optional.of(activeKhuyenMai(LoaiGiamGia.FIXED_AMOUNT,
                BigDecimal.valueOf(50000))));
        when(khuyenmaiRepository.consumeIfAvailable(PROMOTION_ID)).thenReturn(false);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.applyKhuyenMai(new ApplyKhuyenMaiCommand(BOOKING_ID, EMPLOYEE_ID, "SAVE50")));

        assertEquals(ErrorCode.PROMOTION_NOT_SAN_SONG, exception.getErrorCode());
        verify(lichdatRepository, never()).save(any());
    }

    @Test
    void applyKhuyenMaiRejectsCompletedLichDat() {
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(completedLichDat()));
        when(khuyenmaiRepository.findByCode("SAVE50")).thenReturn(Optional.of(activeKhuyenMai(LoaiGiamGia.FIXED_AMOUNT,
                BigDecimal.valueOf(50000))));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.applyKhuyenMai(new ApplyKhuyenMaiCommand(BOOKING_ID, EMPLOYEE_ID, "SAVE50")));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
    }

    @Test
    void cancelDepositedLichDatWithRefundCreatesRefundThanhToan() {
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(depositedLichDat()));
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(thanhtoanRepository.save(any(ThanhToan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final CancelLichDatResult result = service.cancelLichDat(new CancelLichDatCommand(
                BOOKING_ID,
                EMPLOYEE_ID,
                "khachhang requested",
                Money.of(BigDecimal.valueOf(50000)),
                PhuongThuc.TIEN_MAT,
                "RF-1"));

        assertEquals(TrangThaiLichDat.DA_HUY, result.status());
        verify(thanhtoanRepository).save(argThat(thanhtoan -> thanhtoan.getType() == LoaiGiaoDich.HOAN_TIEN
                && thanhtoan.getAmount().amount().compareTo(BigDecimal.valueOf(50000).setScale(2)) == 0));
    }

    @Test
    void cancelCompletedLichDatIsRejected() {
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(completedLichDat()));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.cancelLichDat(new CancelLichDatCommand(BOOKING_ID,
                        EMPLOYEE_ID,
                        "late",
                        Money.zero(),
                        PhuongThuc.TIEN_MAT,
                        null)));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
    }

    @Test
    void cancelPlayingLichDatIsRejectedForNow() {
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(playingLichDat()));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.cancelLichDat(new CancelLichDatCommand(BOOKING_ID,
                        EMPLOYEE_ID,
                        "late",
                        Money.zero(),
                        PhuongThuc.TIEN_MAT,
                        null)));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
    }

    private KhuyenMai activeKhuyenMai(final LoaiGiamGia type, final BigDecimal value) {
        return new KhuyenMai(PROMOTION_ID, "SAVE50", type, Money.of(value), 3,
                LocalDateTime.now().plusDays(1), TrangThaiKhuyenMai.ACTIVE);
    }

    @Test
    void cancelRejectsRefundGreaterThanDeposit() {
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(depositedLichDat()));
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(thanhtoanRepository.save(any(ThanhToan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.cancelLichDat(new CancelLichDatCommand(BOOKING_ID, EMPLOYEE_ID, "Khach huy",
                        Money.of(BigDecimal.valueOf(99_000_000)), PhuongThuc.TIEN_MAT, null)));

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
        verify(lichdatRepository, never()).save(any(LichDat.class));
        verify(thanhtoanRepository, never()).save(any(ThanhToan.class));
    }

    @Test
    void secondKhuyenMaiIsRejectedWithoutConsumingIt() {
        final LichDat lichdat = playingLichDat();
        lichdat.applyKhuyenMai(PROMOTION_ID, Money.of(BigDecimal.TEN));
        when(lichdatRepository.findByIdForUpdate(BOOKING_ID)).thenReturn(Optional.of(lichdat));
        when(khuyenmaiRepository.findByCode("SAVE50")).thenReturn(Optional.of(activeKhuyenMai(LoaiGiamGia.FIXED_AMOUNT,
                BigDecimal.valueOf(50000))));
        when(khuyenmaiRepository.consumeIfAvailable(PROMOTION_ID)).thenReturn(true);
        when(lichdatRepository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThrows(BusinessException.class,
                () -> service.applyKhuyenMai(new ApplyKhuyenMaiCommand(BOOKING_ID, EMPLOYEE_ID, "SAVE50")));

        verify(khuyenmaiRepository, never()).consumeIfAvailable(any());
    }

    private LichDat depositedLichDat() {
        return LichDat.restore(BOOKING_ID, "BK-1", null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, null,
                Money.of(BigDecimal.valueOf(50000)), Money.zero(), Money.zero(), Money.zero(),
                Money.zero(), Money.zero(), TrangThaiLichDat.DA_COC, null, null);
    }

    private LichDat playingLichDat() {
        return LichDat.restore(BOOKING_ID, "BK-1", null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, null,
                Money.of(BigDecimal.valueOf(50000)), Money.of(BigDecimal.valueOf(200000)),
                Money.zero(), Money.zero(), Money.zero(), Money.zero(), TrangThaiLichDat.DANG_CHOI, null, null);
    }

    private LichDat completedLichDat() {
        return LichDat.restore(BOOKING_ID, "BK-1", null, EMPLOYEE_ID, COURT_ID, TIME_RANGE, null,
                Money.of(BigDecimal.valueOf(50000)), Money.of(BigDecimal.valueOf(200000)),
                Money.zero(), Money.zero(), Money.zero(), Money.of(BigDecimal.valueOf(150000)),
                TrangThaiLichDat.HOAN_THANH, null, null);
    }
}



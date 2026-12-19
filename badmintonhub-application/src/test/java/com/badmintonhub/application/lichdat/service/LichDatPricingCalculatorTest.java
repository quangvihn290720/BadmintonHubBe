package com.badmintonhub.application.lichdat.service;

import com.badmintonhub.application.khunggio.port.out.KhungGioPricingPort;
import com.badmintonhub.application.loaisan.port.out.LoaiSanPricingPort;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LichDatPricingCalculatorTest {

    private static final LoaiSanId COURT_ID = new LoaiSanId(UUID.fromString("22222222-2222-2222-2222-222222222222"));
    private static final TimeRange TIME_RANGE = new TimeRange(
            LocalDateTime.of(2026, 6, 5, 18, 0),
            LocalDateTime.of(2026, 6, 5, 20, 0));

    private LoaiSanPricingPort loaisanPricingPort;
    private KhungGioPricingPort khungGioPricingPort;
    private LichDatPricingCalculator calculator;

    @BeforeEach
    void setUp() {
        loaisanPricingPort = mock(LoaiSanPricingPort.class);
        khungGioPricingPort = mock(KhungGioPricingPort.class);
        calculator = new LichDatPricingCalculator(loaisanPricingPort, khungGioPricingPort);
        when(loaisanPricingPort.basePricePerHour(COURT_ID)).thenReturn(Money.of(BigDecimal.valueOf(100000)));
        when(khungGioPricingPort.multiplierAt(org.mockito.ArgumentMatchers.any())).thenReturn(BigDecimal.ONE);
    }

    @Test
    void calculateLoaiSanAmountUsesScheduledSlotOnly() {
        final LichDat lichdat = playingLichDat();
        final Money amount = calculator.calculateLoaiSanAmount(lichdat, LocalDateTime.of(2026, 6, 5, 20, 30));
        assertEquals(BigDecimal.valueOf(200000).setScale(2), amount.amount());
    }

    @Test
    void calculateOvertimeAmountRoundsThirtyMinutes() {
        final LichDat lichdat = playingLichDat();
        final Money amount = calculator.calculateOvertimeAmount(lichdat, LocalDateTime.of(2026, 6, 5, 20, 30));
        assertEquals(BigDecimal.valueOf(50000).setScale(2), amount.amount());
    }

    @ParameterizedTest
    @CsvSource({"15, 0", "16, 30", "40, 30", "41, 60", "75, 60", "76, 90", "100, 90", "101, 120", "180, 180"})
    void overtimeIsBilledForEveryHourNotOnlyTheFirst(final int overtimeMinutes, final int billedMinutes) {
        final Money amount = calculator.calculateOvertimeAmount(playingLichDat(),
                TIME_RANGE.endTime().plusMinutes(overtimeMinutes));
        assertEquals(new BigDecimal(100000 * billedMinutes / 60).setScale(2), amount.amount());
    }

    private LichDat playingLichDat() {
        return LichDat.restore(
                new LichDatId(UUID.randomUUID()),
                "BK-1",
                null,
                new NhanVienId(UUID.randomUUID()),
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
                null,
                null,
                null,
                BigDecimal.ONE
        );
    }
}

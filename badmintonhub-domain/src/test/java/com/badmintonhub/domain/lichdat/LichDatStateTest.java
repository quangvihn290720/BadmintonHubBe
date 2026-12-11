package com.badmintonhub.domain.lichdat;

import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LichDatStateTest {

    private final KhachHangId owner = new KhachHangId(UUID.randomUUID());

    private LichDat newLichDat() {
        final LocalDateTime start = LocalDateTime.now().plusDays(1);
        return LichDat.create("LD-TEST", owner, new NhanVienId(UUID.randomUUID()), new LoaiSanId(UUID.randomUUID()),
                new TimeRange(start, start.plusHours(1)));
    }

    @Test
    void happyPathDaCocToDangChoiToHoanThanh() {
        final LichDat lichdat = newLichDat();
        assertEquals(TrangThaiLichDat.DA_COC, lichdat.state().status());
        lichdat.checkIn();
        assertEquals(TrangThaiLichDat.DANG_CHOI, lichdat.getStatus());
        lichdat.addServiceAmount(Money.of(java.math.BigDecimal.TEN));
        lichdat.complete(LocalDateTime.now(),
                Money.zero(),
                Money.zero(),
                Money.of(java.math.BigDecimal.TEN),
                Money.zero());
        assertEquals(TrangThaiLichDat.HOAN_THANH, lichdat.getStatus());
        assertThrows(BusinessException.class, () -> lichdat.cancel("late"));
    }

    @Test
    void cancelledBookingRejectsFurtherTransitions() {
        final LichDat lichdat = newLichDat();
        lichdat.cancel("customer");
        assertEquals(TrangThaiLichDat.DA_HUY, lichdat.getStatus());
        assertThrows(BusinessException.class, () -> lichdat.cancel("again"));
        assertThrows(BusinessException.class, lichdat::checkIn);
    }

    @Test
    void playingBookingCannotBeCancelledOrRescheduled() {
        final LichDat lichdat = newLichDat();
        lichdat.checkIn();
        assertThrows(BusinessException.class, () -> lichdat.cancel("x"));
        assertThrows(BusinessException.class,
                () -> lichdat.withSchedule(lichdat.getLoaiSanId(), lichdat.getTimeRange()));
    }

    @Test
    void ownershipCheck() {
        final LichDat lichdat = newLichDat();
        assertTrue(lichdat.isOwnedBy(owner));
        assertFalse(lichdat.isOwnedBy(new KhachHangId(UUID.randomUUID())));
        assertFalse(lichdat.isOwnedBy(null));
    }

    @Test
    void onlineBookingAwaitsDepositBeforeItCanBeUsed() {
        final LocalDateTime start = LocalDateTime.now().plusDays(1);
        final LichDat lichdat = LichDat.createAwaitingDeposit("LD-ONLINE", owner, new NhanVienId(UUID.randomUUID()),
                new LoaiSanId(UUID.randomUUID()), new TimeRange(start, start.plusHours(1)));

        assertEquals(TrangThaiLichDat.CHO_COC, lichdat.getStatus());
        assertTrue(lichdat.isAwaitingDeposit());
        assertTrue(lichdat.state().isActive(), "a pending deposit still holds the slot");
        assertThrows(BusinessException.class, lichdat::checkIn);
        assertThrows(BusinessException.class,
                () -> lichdat.withSchedule(lichdat.getLoaiSanId(), lichdat.getTimeRange()));
        assertThrows(BusinessException.class, () -> lichdat.applyKhuyenMai(
                new com.badmintonhub.domain.khuyenmai.KhuyenMaiId(UUID.randomUUID()), Money.zero()));

        lichdat.confirmDeposit(Money.of(java.math.BigDecimal.valueOf(30000)));
        assertEquals(TrangThaiLichDat.DA_COC, lichdat.getStatus());
        assertFalse(lichdat.isAwaitingDeposit());
        lichdat.checkIn();
        assertEquals(TrangThaiLichDat.DANG_CHOI, lichdat.getStatus());
    }

    @Test
    void pendingDepositCanBeCancelled() {
        final LocalDateTime start = LocalDateTime.now().plusDays(1);
        final LichDat lichdat = LichDat.createAwaitingDeposit("LD-ONLINE", owner, new NhanVienId(UUID.randomUUID()),
                new LoaiSanId(UUID.randomUUID()), new TimeRange(start, start.plusHours(1)));

        lichdat.cancel("expired");

        assertEquals(TrangThaiLichDat.DA_HUY, lichdat.getStatus());
        assertThrows(BusinessException.class, () -> lichdat.confirmDeposit(Money.zero()));
    }
}

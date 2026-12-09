package com.badmintonhub.domain.lichdat.state;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;

/**
 * Đã đặt cọc: được check-in, đổi lịch, áp khuyến mãi, hủy.
 */
final class DaCocState implements LichDatState {

    static final DaCocState INSTANCE = new DaCocState();

    private DaCocState() {
    }

    @Override
    public TrangThaiLichDat status() {
        return TrangThaiLichDat.DA_COC;
    }

    @Override
    public TrangThaiLichDat confirmDeposit() {
        return TrangThaiLichDat.DA_COC;
    }

    @Override
    public TrangThaiLichDat checkIn() {
        return TrangThaiLichDat.DANG_CHOI;
    }

    @Override
    public void ensureCanApplyKhuyenMai() {
        // allowed
    }

    @Override
    public void ensureCanReschedule() {
        // allowed
    }

    @Override
    public TrangThaiLichDat cancel() {
        return TrangThaiLichDat.DA_HUY;
    }

    @Override
    public boolean isActive() {
        return true;
    }
}

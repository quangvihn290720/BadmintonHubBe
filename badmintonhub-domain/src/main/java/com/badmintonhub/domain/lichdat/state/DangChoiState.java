package com.badmintonhub.domain.lichdat.state;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;

/**
 * Đang chơi: được thêm dịch vụ, áp khuyến mãi, check-out (hoàn thành); không được hủy.
 */
final class DangChoiState implements LichDatState {

    static final DangChoiState INSTANCE = new DangChoiState();

    private DangChoiState() {
    }

    @Override
    public TrangThaiLichDat status() {
        return TrangThaiLichDat.DANG_CHOI;
    }

    @Override
    public void ensureCanAddService() {
        // allowed
    }

    @Override
    public TrangThaiLichDat complete() {
        return TrangThaiLichDat.HOAN_THANH;
    }

    @Override
    public void ensureCanApplyKhuyenMai() {
        // allowed
    }

    @Override
    public TrangThaiLichDat cancel() {
        throw LichDatState.invalid("Playing lichdat cannot be cancelled");
    }

    @Override
    public boolean isActive() {
        return true;
    }
}

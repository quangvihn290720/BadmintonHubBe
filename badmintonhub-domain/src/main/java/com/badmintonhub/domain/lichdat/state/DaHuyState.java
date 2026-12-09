package com.badmintonhub.domain.lichdat.state;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;

/**
 * Trạng thái kết thúc: đã hủy.
 */
final class DaHuyState implements LichDatState {

    static final DaHuyState INSTANCE = new DaHuyState();

    private DaHuyState() {
    }

    @Override
    public TrangThaiLichDat status() {
        return TrangThaiLichDat.DA_HUY;
    }

    @Override
    public TrangThaiLichDat cancel() {
        throw LichDatState.invalid("LichDat is already cancelled");
    }
}

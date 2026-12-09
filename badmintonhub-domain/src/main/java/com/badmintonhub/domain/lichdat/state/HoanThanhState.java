package com.badmintonhub.domain.lichdat.state;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;

/**
 * Trạng thái kết thúc: đã thanh toán xong.
 */
final class HoanThanhState implements LichDatState {

    static final HoanThanhState INSTANCE = new HoanThanhState();

    private HoanThanhState() {
    }

    @Override
    public TrangThaiLichDat status() {
        return TrangThaiLichDat.HOAN_THANH;
    }

    @Override
    public TrangThaiLichDat cancel() {
        throw LichDatState.invalid("Completed lichdat cannot be cancelled");
    }
}

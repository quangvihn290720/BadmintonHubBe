package com.badmintonhub.domain.lichdat.state;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;

/**
 * Chờ cọc: khách đã giữ chỗ online nhưng chưa chuyển tiền cọc. Khung giờ vẫn bị giữ (để không ai đặt chồng), chỉ được
 * xác nhận cọc hoặc hủy; chưa được check-in, đổi lịch hay áp khuyến mãi.
 */
final class ChoCocState implements LichDatState {

    static final ChoCocState INSTANCE = new ChoCocState();

    private ChoCocState() {
    }

    @Override
    public TrangThaiLichDat status() {
        return TrangThaiLichDat.CHO_COC;
    }

    @Override
    public TrangThaiLichDat confirmDeposit() {
        return TrangThaiLichDat.DA_COC;
    }

    @Override
    public TrangThaiLichDat checkIn() {
        throw LichDatState.invalid("Deposit has not been paid yet");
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

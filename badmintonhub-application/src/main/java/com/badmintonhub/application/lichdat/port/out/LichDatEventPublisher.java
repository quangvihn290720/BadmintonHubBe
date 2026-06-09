package com.badmintonhub.application.lichdat.port.out;

import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.chitietdichvu.ChiTietDichVu;
import com.badmintonhub.domain.thanhtoan.ThanhToan;

public interface LichDatEventPublisher {

    void publishLichDatCreated(LichDat lichdat);

    default void publishLichDatCheckedIn(final LichDat lichdat) {
    }

    default void publishDichVuAdded(final LichDat lichdat, final ChiTietDichVu item) {
    }

    default void publishLichDatCompleted(final LichDat lichdat) {
    }

    default void publishKhuyenMaiApplied(final LichDat lichdat, final String khuyenmaiCode) {
    }

    default void publishLichDatCancelled(final LichDat lichdat) {
    }

    default void publishLichDatRescheduled(final LichDat lichdat) {
    }

    default void publishThanhToanCreated(final ThanhToan thanhtoan) {
    }
}


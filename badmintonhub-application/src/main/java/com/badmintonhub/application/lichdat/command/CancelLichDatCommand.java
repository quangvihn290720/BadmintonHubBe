package com.badmintonhub.application.lichdat.command;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;
import com.badmintonhub.domain.shared.Money;

public record CancelLichDatCommand(
        LichDatId lichdatId,
        NhanVienId nhanvienId,
        String reason,
        Money refundAmount,
        PhuongThuc refundPhuongThuc,
        String transactionCode
) {
}



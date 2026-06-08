package com.badmintonhub.application.lichdat.command;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;

import java.time.LocalDateTime;

public record CheckOutLichDatCommand(
        LichDatId lichdatId,
        NhanVienId nhanvienId,
        LocalDateTime actualEndTime,
        PhuongThuc thanhtoanMethod,
        String transactionCode,
        Money overtimeAmount
) {
}



package com.badmintonhub.application.lichdat.command;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.dichvu.DichVuId;

public record AddChiTietDichVuCommand(
        LichDatId lichdatId,
        NhanVienId nhanvienId,
        DichVuId dichVuId,
        int quantity,
        String note
) {
}


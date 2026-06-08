package com.badmintonhub.application.lichdat.command;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.nhanvien.NhanVienId;

public record CheckInLichDatCommand(LichDatId lichdatId, NhanVienId nhanvienId) {
}


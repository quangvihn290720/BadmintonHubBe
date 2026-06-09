package com.badmintonhub.application.lichdat.command;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.shared.TimeRange;

public record RescheduleLichDatCommand(LichDatId lichdatId, NhanVienId nhanvienId, LoaiSanId loaisanId,
                                       TimeRange timeRange) {
}

package com.badmintonhub.application.lichdat.result;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.shared.TimeRange;

public record RescheduleLichDatResult(LichDatId lichdatId, String lichdatCode, LoaiSanId loaisanId, TimeRange timeRange,
                                      TrangThaiLichDat status) {
}

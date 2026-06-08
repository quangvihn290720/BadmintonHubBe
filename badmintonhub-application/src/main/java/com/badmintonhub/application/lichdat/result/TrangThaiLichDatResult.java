package com.badmintonhub.application.lichdat.result;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;

public record TrangThaiLichDatResult(
        LichDatId lichdatId,
        String lichdatCode,
        TrangThaiLichDat status
) {
}



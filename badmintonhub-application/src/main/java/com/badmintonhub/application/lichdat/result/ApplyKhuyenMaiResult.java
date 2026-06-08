package com.badmintonhub.application.lichdat.result;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.shared.Money;

public record ApplyKhuyenMaiResult(
        LichDatId lichdatId,
        String khuyenmaiCode,
        Money discountAmount,
        TrangThaiLichDat status
) {
}



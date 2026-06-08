package com.badmintonhub.application.lichdat.result;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.dichvu.DichVuId;
import com.badmintonhub.domain.shared.Money;

public record AddChiTietDichVuResult(
        LichDatId lichdatId,
        DichVuId dichVuId,
        int quantity,
        Money unitPrice,
        Money lineTotal,
        Money updatedLichDatServiceAmount
) {
}


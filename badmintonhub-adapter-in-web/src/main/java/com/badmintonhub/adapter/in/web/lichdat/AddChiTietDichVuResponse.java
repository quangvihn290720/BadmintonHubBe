package com.badmintonhub.adapter.in.web.lichdat;

import java.math.BigDecimal;
import java.util.UUID;

public record AddChiTietDichVuResponse(
        UUID lichdatId,
        UUID dichVuId,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        BigDecimal updatedLichDatServiceAmount
) {
}


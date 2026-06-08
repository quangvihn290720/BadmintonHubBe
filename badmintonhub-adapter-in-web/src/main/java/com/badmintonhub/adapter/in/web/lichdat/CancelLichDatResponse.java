package com.badmintonhub.adapter.in.web.lichdat;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;

import java.math.BigDecimal;
import java.util.UUID;

public record CancelLichDatResponse(
        UUID lichdatId,
        String lichdatCode,
        TrangThaiLichDat status,
        String cancelledReason,
        BigDecimal refundAmount,
        UUID refundThanhToanId
) {
}



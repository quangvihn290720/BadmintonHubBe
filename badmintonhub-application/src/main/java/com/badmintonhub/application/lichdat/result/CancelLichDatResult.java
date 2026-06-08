package com.badmintonhub.application.lichdat.result;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.thanhtoan.ThanhToanId;
import com.badmintonhub.domain.shared.Money;

public record CancelLichDatResult(
        LichDatId lichdatId,
        String lichdatCode,
        TrangThaiLichDat status,
        String cancelledReason,
        Money refundAmount,
        ThanhToanId refundThanhToanId
) {
}



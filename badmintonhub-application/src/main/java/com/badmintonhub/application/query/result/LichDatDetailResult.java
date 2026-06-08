package com.badmintonhub.application.query.result;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record LichDatDetailResult(
        UUID id,
        String lichdatCode,
        UUID khachhangId,
        UUID nhanvienId,
        UUID loaisanId,
        UUID khuyenmaiId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        LocalDateTime actualEndTime,
        BigDecimal depositAmount,
        BigDecimal loaisanAmount,
        BigDecimal overtimeAmount,
        BigDecimal serviceAmount,
        BigDecimal discountAmount,
        BigDecimal finalAmount,
        String status,
        String cancelledReason,
        List<ChiTietDichVuSummaryResult> dichVus,
        List<ThanhToanSummaryResult> thanhtoans
) {
}


package com.badmintonhub.adapter.in.web.query;

import com.badmintonhub.application.query.result.ChiTietDichVuSummaryResult;
import com.badmintonhub.application.query.result.ThanhToanSummaryResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record LichDatDetailResponse(UUID id, String lichdatCode, UUID khachhangId, UUID nhanvienId, UUID loaisanId,
                                    UUID khuyenmaiId, LocalDateTime startTime, LocalDateTime endTime,
                                    LocalDateTime actualEndTime, BigDecimal depositAmount, BigDecimal loaisanAmount,
                                    BigDecimal overtimeAmount, BigDecimal serviceAmount, BigDecimal discountAmount,
                                    BigDecimal finalAmount, String status, String cancelledReason,
                                    List<ChiTietDichVuSummaryResult> dichVus, List<ThanhToanSummaryResult> thanhtoans) {
}


package com.badmintonhub.application.query.result;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ScheduleLichDatResult(UUID lichdatId, String lichdatCode, UUID loaisanId, String loaisanCode,
                                    LocalDateTime startTime, LocalDateTime endTime, String status,
                                    BigDecimal depositAmount, UUID khachhangId, String khachhangName,
                                    String khachhangPhone,
                                    LocalDateTime actualEndTime, BigDecimal loaisanAmount, BigDecimal overtimeAmount,
                                    BigDecimal serviceAmount, BigDecimal discountAmount, BigDecimal finalAmount,
                                    List<ChiTietDichVuSummaryResult> dichVus, LocalDateTime createdAt) {
}


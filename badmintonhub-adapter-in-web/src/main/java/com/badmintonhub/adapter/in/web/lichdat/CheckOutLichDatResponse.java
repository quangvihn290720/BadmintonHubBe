package com.badmintonhub.adapter.in.web.lichdat;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;

import java.math.BigDecimal;
import java.util.UUID;

public record CheckOutLichDatResponse(UUID lichdatId, String lichdatCode, TrangThaiLichDat status,
                                      BigDecimal loaisanAmount, BigDecimal overtimeAmount, BigDecimal serviceAmount,
                                      BigDecimal discountAmount, BigDecimal depositAmount, BigDecimal finalAmount,
                                      UUID thanhtoanId) {
}



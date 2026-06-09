package com.badmintonhub.adapter.in.web.lichdat;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;

import java.math.BigDecimal;
import java.util.UUID;

public record ApplyKhuyenMaiResponse(UUID lichdatId, String khuyenmaiCode, BigDecimal discountAmount,
                                     TrangThaiLichDat status) {
}



package com.badmintonhub.application.admin.result;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AdminKhuyenMaiResult(UUID id, String code, String loaiGiamGia, BigDecimal discountValue,
                                   int remainingQuantity, LocalDateTime expiredAt, String status) {
}


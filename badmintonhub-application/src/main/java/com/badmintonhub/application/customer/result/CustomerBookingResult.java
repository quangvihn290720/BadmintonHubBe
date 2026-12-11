package com.badmintonhub.application.customer.result;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record CustomerBookingResult(UUID lichdatId, String lichdatCode, UUID loaisanId, String loaisanCode,
                                    LocalDateTime startTime, LocalDateTime endTime, String status,
                                    BigDecimal depositAmount, BigDecimal finalAmount, String cancelledReason,
                                    LocalDateTime createdAt, LocalDateTime depositDueAt) {

    /**
     * Hạn chót chuyển khoản cọc, chỉ có nghĩa khi đơn đang ở trạng thái CHO_COC.
     */
    public CustomerBookingResult withDepositDueAt(final LocalDateTime dueAt) {
        return new CustomerBookingResult(lichdatId, lichdatCode, loaisanId, loaisanCode, startTime, endTime, status,
                depositAmount, finalAmount, cancelledReason, createdAt, dueAt);
    }
}

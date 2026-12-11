package com.badmintonhub.application.customer.result;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Thông tin tiền cọc của một đơn online: số tiền, mã QR (khi còn chờ cọc) và hạn chót chuyển khoản.
 *
 * @param simulationAvailable môi trường demo cho phép bấm "mô phỏng đã chuyển khoản" thay cho webhook của ngân hàng
 */
public record CustomerDepositResult(UUID lichdatId, String lichdatCode, String bookingStatus, BigDecimal amount,
                                    String paymentStatus, String qrPayload, LocalDateTime dueAt,
                                    boolean simulationAvailable) {
}

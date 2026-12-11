package com.badmintonhub.application.customer.port.in;

import com.badmintonhub.application.customer.result.CustomerBookingResult;
import com.badmintonhub.application.customer.result.CustomerDepositResult;
import com.badmintonhub.application.customer.result.OccupiedSlotResult;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface CustomerBookingUseCase {

    CustomerBookingResult create(UUID accountId, UUID loaisanId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * Như {@link #create(UUID, UUID, LocalDateTime, LocalDateTime)}; {@code requestedKhachhangId} lấy từ request body
     * và bị bỏ qua, trừ khi stack demo lỗ hổng bật mass assignment.
     */
    default CustomerBookingResult create(UUID accountId,
                                         UUID loaisanId,
                                         LocalDateTime startTime,
                                         LocalDateTime endTime,
                                         UUID requestedKhachhangId) {
        return create(accountId, loaisanId, startTime, endTime);
    }

    List<CustomerBookingResult> listMine(UUID accountId);

    CustomerBookingResult getMine(UUID accountId, UUID lichdatId);

    CustomerBookingResult cancelMine(UUID accountId, UUID lichdatId, String reason);

    CustomerBookingResult checkInMine(UUID accountId, UUID lichdatId);

    List<OccupiedSlotResult> availability(UUID accountId, LocalDate date);

    /**
     * Số tiền cọc, mã QR và hạn chót của một đơn của chính người gọi.
     */
    CustomerDepositResult depositOf(UUID accountId, UUID lichdatId);

    /**
     * Chỉ dành cho môi trường demo: giả lập ngân hàng báo đã nhận tiền cọc (thay cho webhook thật).
     */
    CustomerBookingResult simulateDepositPayment(UUID accountId, UUID lichdatId);
}

package com.badmintonhub.application.customer.port.in;

import java.util.List;
import java.util.UUID;

/**
 * Tự hủy các đơn online quá hạn chuyển khoản cọc để nhả khung giờ cho người khác.
 */
public interface ExpireOverdueDepositsUseCase {

    List<UUID> findOverdue();

    /**
     * Hủy một đơn quá hạn; trả {@code false} nếu đơn đã được cọc hoặc đã bị hủy trước đó.
     */
    boolean expire(UUID lichdatId);
}

package com.badmintonhub.application.payment.port.out;

import com.badmintonhub.application.payment.result.PaymentIntentResult;
import com.badmintonhub.domain.shared.Money;

import java.util.Optional;
import java.util.UUID;

public interface PaymentGatewayPort {

    PaymentIntentResult createIntent(UUID lichdatId, Money amount);

    PaymentIntentResult getStatus(UUID intentId);

    PaymentIntentResult confirmIntent(UUID intentId, String webhookSecret);

    /**
     * Intent mới nhất của một đơn (để khách xem lại mã QR cọc).
     */
    Optional<PaymentIntentResult> findLatestByLichDat(UUID lichdatId);

    /**
     * Đánh dấu EXPIRED mọi intent còn PENDING của đơn (đơn bị hủy vì quá hạn cọc).
     */
    void expirePendingByLichDat(UUID lichdatId);
}

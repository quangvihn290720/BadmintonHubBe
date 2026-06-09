package com.badmintonhub.application.payment.port.out;

import com.badmintonhub.application.payment.result.PaymentIntentResult;
import com.badmintonhub.domain.shared.Money;

import java.util.UUID;

public interface PaymentGatewayPort {

    PaymentIntentResult createIntent(UUID lichdatId, Money amount);

    PaymentIntentResult getStatus(UUID intentId);

    PaymentIntentResult confirmIntent(UUID intentId, String webhookSecret);
}

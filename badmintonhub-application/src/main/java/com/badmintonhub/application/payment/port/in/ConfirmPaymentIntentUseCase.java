package com.badmintonhub.application.payment.port.in;

import com.badmintonhub.application.payment.result.PaymentIntentResult;

import java.util.UUID;

public interface ConfirmPaymentIntentUseCase {

    PaymentIntentResult confirmIntent(UUID intentId, String webhookSecret);
}

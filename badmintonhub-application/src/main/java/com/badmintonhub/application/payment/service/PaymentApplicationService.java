package com.badmintonhub.application.payment.service;

import com.badmintonhub.application.payment.port.in.ConfirmPaymentIntentUseCase;
import com.badmintonhub.application.payment.port.in.CreatePaymentIntentUseCase;
import com.badmintonhub.application.payment.port.in.GetPaymentIntentStatusUseCase;
import com.badmintonhub.application.payment.port.out.PaymentGatewayPort;
import com.badmintonhub.application.payment.result.PaymentIntentResult;
import com.badmintonhub.domain.shared.Money;

import java.util.Objects;
import java.util.UUID;

public class PaymentApplicationService implements CreatePaymentIntentUseCase, GetPaymentIntentStatusUseCase,
        ConfirmPaymentIntentUseCase {

    private final PaymentGatewayPort paymentGatewayPort;

    public PaymentApplicationService(final PaymentGatewayPort paymentGatewayPort) {
        this.paymentGatewayPort = Objects.requireNonNull(paymentGatewayPort);
    }

    @Override
    public PaymentIntentResult createIntent(final UUID lichdatId, final Money amount) {
        return paymentGatewayPort.createIntent(lichdatId, amount);
    }

    @Override
    public PaymentIntentResult getStatus(final UUID intentId) {
        return paymentGatewayPort.getStatus(intentId);
    }

    @Override
    public PaymentIntentResult confirmIntent(final UUID intentId, final String webhookSecret) {
        return paymentGatewayPort.confirmIntent(intentId, webhookSecret);
    }
}

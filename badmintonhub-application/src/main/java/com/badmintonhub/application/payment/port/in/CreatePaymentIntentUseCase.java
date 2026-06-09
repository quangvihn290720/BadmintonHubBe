package com.badmintonhub.application.payment.port.in;

import com.badmintonhub.application.payment.result.PaymentIntentResult;
import com.badmintonhub.domain.shared.Money;

import java.util.UUID;

public interface CreatePaymentIntentUseCase {

    PaymentIntentResult createIntent(UUID lichdatId, Money amount);
}

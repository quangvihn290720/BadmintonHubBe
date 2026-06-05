package com.badmintonhub.application.payment.port.out;

import com.badmintonhub.domain.payment.Payment;

public interface PaymentRepository {

    Payment save(Payment payment);
}

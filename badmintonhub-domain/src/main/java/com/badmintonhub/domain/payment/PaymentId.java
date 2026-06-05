package com.badmintonhub.domain.payment;

import java.util.UUID;

public record PaymentId(UUID value) {

    public PaymentId {
        if (value == null) {
            throw new IllegalArgumentException("Payment id must not be null");
        }
    }

    public static PaymentId newId() {
        return new PaymentId(UUID.randomUUID());
    }
}

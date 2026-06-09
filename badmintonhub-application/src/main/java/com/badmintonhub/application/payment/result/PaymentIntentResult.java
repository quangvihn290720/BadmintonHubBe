package com.badmintonhub.application.payment.result;

import com.badmintonhub.application.payment.PaymentIntentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PaymentIntentResult(UUID id, UUID lichdatId, BigDecimal amount, PaymentIntentStatus status,
                                  String qrPayload, String webhookSecret, LocalDateTime createdAt,
                                  LocalDateTime confirmedAt) {
}

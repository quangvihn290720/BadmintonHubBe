package com.badmintonhub.adapter.out.persistence.payment;

import com.badmintonhub.application.payment.PaymentIntentStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payment_intents")
class PaymentIntentJpaEntity {

    @Id
    private UUID id;
    @Column(name = "lichdat_id", nullable = false)
    private UUID lichdatId;
    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PaymentIntentStatus status;
    @Column(name = "qr_payload", nullable = false, length = 500)
    private String qrPayload;
    @Column(name = "webhook_secret", nullable = false, length = 100)
    private String webhookSecret;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    UUID getId() {
        return id;
    }

    UUID getLichdatId() {
        return lichdatId;
    }

    BigDecimal getAmount() {
        return amount;
    }

    PaymentIntentStatus getStatus() {
        return status;
    }

    String getQrPayload() {
        return qrPayload;
    }

    String getWebhookSecret() {
        return webhookSecret;
    }

    LocalDateTime getCreatedAt() {
        return createdAt;
    }

    LocalDateTime getConfirmedAt() {
        return confirmedAt;
    }

    void setId(UUID id) {
        this.id = id;
    }

    void setLichdatId(UUID lichdatId) {
        this.lichdatId = lichdatId;
    }

    void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    void setStatus(PaymentIntentStatus status) {
        this.status = status;
    }

    void setQrPayload(String qrPayload) {
        this.qrPayload = qrPayload;
    }

    void setWebhookSecret(String webhookSecret) {
        this.webhookSecret = webhookSecret;
    }

    void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    void setConfirmedAt(LocalDateTime confirmedAt) {
        this.confirmedAt = confirmedAt;
    }
}

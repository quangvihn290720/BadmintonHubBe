package com.badmintonhub.adapter.out.persistence.payment;

import com.badmintonhub.domain.payment.PaymentMethod;
import com.badmintonhub.domain.payment.PaymentStatus;
import com.badmintonhub.domain.payment.PaymentType;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payments")
class PaymentJpaEntity {

    @Id
    private UUID id;
    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;
    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_type", nullable = false, length = 30)
    private PaymentType paymentType;
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    private PaymentMethod paymentMethod;
    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    @Column(name = "transaction_code", length = 100)
    private String transactionCode;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PaymentStatus status;
    @Column(name = "paid_at", nullable = false)
    private LocalDateTime paidAt;

    void setId(UUID id) { this.id = id; }
    void setBookingId(UUID bookingId) { this.bookingId = bookingId; }
    void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    void setPaymentType(PaymentType paymentType) { this.paymentType = paymentType; }
    void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }
    void setAmount(BigDecimal amount) { this.amount = amount; }
    void setTransactionCode(String transactionCode) { this.transactionCode = transactionCode; }
    void setStatus(PaymentStatus status) { this.status = status; }
    void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
}

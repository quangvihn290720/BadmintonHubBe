package com.badmintonhub.adapter.out.persistence.payment;

import com.badmintonhub.application.payment.port.out.PaymentRepository;
import com.badmintonhub.domain.payment.Payment;
import org.springframework.stereotype.Repository;

@Repository
class PaymentRepositoryAdapter implements PaymentRepository {

    private final PaymentJpaRepository repository;

    PaymentRepositoryAdapter(final PaymentJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Payment save(final Payment payment) {
        final PaymentJpaEntity entity = new PaymentJpaEntity();
        entity.setId(payment.getId().value());
        entity.setBookingId(payment.getBookingId().value());
        entity.setEmployeeId(payment.getEmployeeId().value());
        entity.setPaymentType(payment.getType());
        entity.setPaymentMethod(payment.getMethod());
        entity.setAmount(payment.getAmount().amount());
        entity.setTransactionCode(payment.getTransactionCode());
        entity.setStatus(payment.getStatus());
        entity.setPaidAt(payment.getPaidAt());
        repository.save(entity);
        return payment;
    }
}

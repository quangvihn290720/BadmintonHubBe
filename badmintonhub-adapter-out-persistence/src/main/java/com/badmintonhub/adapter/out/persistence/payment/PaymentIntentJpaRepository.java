package com.badmintonhub.adapter.out.persistence.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import com.badmintonhub.application.payment.PaymentIntentStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface PaymentIntentJpaRepository extends JpaRepository<PaymentIntentJpaEntity, UUID> {

    Optional<PaymentIntentJpaEntity> findFirstByLichdatIdOrderByCreatedAtDesc(UUID lichdatId);

    List<PaymentIntentJpaEntity> findByLichdatIdAndStatus(UUID lichdatId, PaymentIntentStatus status);
}

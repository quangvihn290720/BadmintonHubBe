package com.badmintonhub.adapter.out.persistence.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface PaymentIntentJpaRepository extends JpaRepository<PaymentIntentJpaEntity, UUID> {
}

package com.badmintonhub.adapter.out.persistence.booking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface CourtJpaRepository extends JpaRepository<CourtJpaEntity, UUID> {

    boolean existsByIdAndStatus(UUID id, String status);
}

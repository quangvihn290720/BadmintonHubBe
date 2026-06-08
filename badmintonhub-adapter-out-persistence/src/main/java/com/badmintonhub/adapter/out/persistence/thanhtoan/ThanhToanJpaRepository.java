package com.badmintonhub.adapter.out.persistence.thanhtoan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface ThanhToanJpaRepository extends JpaRepository<ThanhToanJpaEntity, UUID> {
}


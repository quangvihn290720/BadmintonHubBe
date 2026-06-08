package com.badmintonhub.adapter.out.persistence.lichdat;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface LoaiSanJpaRepository extends JpaRepository<LoaiSanJpaEntity, UUID> {

    boolean existsByIdAndStatus(UUID id, String status);
}


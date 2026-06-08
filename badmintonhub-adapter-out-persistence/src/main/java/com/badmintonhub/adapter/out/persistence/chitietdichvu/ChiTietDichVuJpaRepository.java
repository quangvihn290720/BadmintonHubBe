package com.badmintonhub.adapter.out.persistence.chitietdichvu;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface ChiTietDichVuJpaRepository extends JpaRepository<ChiTietDichVuJpaEntity, UUID> {
}


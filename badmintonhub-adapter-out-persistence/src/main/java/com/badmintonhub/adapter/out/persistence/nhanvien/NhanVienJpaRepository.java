package com.badmintonhub.adapter.out.persistence.nhanvien;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface NhanVienJpaRepository extends JpaRepository<NhanVienJpaEntity, UUID> {

    Optional<NhanVienJpaEntity> findByUsername(String username);
}


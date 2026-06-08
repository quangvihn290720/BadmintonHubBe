package com.badmintonhub.adapter.out.persistence.khuyenmai;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

interface KhuyenMaiJpaRepository extends JpaRepository<KhuyenMaiJpaEntity, UUID> {

    Optional<KhuyenMaiJpaEntity> findByCode(String code);

    @Modifying
    @Query("""
            update KhuyenMaiJpaEntity khuyenmai
            set khuyenmai.remainingQuantity = khuyenmai.remainingQuantity - 1
            where khuyenmai.id = :id
              and khuyenmai.status = com.badmintonhub.domain.khuyenmai.TrangThaiKhuyenMai.ACTIVE
              and khuyenmai.expiredAt > current_timestamp
              and khuyenmai.remainingQuantity > 0
            """)
    int consumeIfAvailable(@Param("id") UUID id);
}



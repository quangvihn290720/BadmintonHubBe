package com.badmintonhub.adapter.out.persistence.thanhtoan;

import com.badmintonhub.domain.thanhtoan.LoaiGiaoDich;
import com.badmintonhub.domain.thanhtoan.TrangThaiThanhToan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface ThanhToanJpaRepository extends JpaRepository<ThanhToanJpaEntity, UUID> {

    boolean existsByLichdatIdAndThanhtoanTypeAndStatus(UUID lichdatId, LoaiGiaoDich thanhtoanType, TrangThaiThanhToan status);

    java.util.Optional<ThanhToanJpaEntity> findFirstByLichdatIdAndThanhtoanTypeAndStatusOrderByPaidAtDesc(
            UUID lichdatId, LoaiGiaoDich thanhtoanType, TrangThaiThanhToan status);
}


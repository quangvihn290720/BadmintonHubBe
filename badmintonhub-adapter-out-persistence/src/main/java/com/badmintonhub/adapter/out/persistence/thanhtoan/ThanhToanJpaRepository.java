package com.badmintonhub.adapter.out.persistence.thanhtoan;

import com.badmintonhub.domain.thanhtoan.LoaiGiaoDich;
import com.badmintonhub.domain.thanhtoan.TrangThaiThanhToan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

interface ThanhToanJpaRepository extends JpaRepository<ThanhToanJpaEntity, UUID> {

    boolean existsByLichdatIdAndThanhtoanTypeAndStatus(UUID lichdatId,
                                                       LoaiGiaoDich thanhtoanType,
                                                       TrangThaiThanhToan status);

    java.util.Optional<ThanhToanJpaEntity> findFirstByLichdatIdAndThanhtoanTypeAndStatusOrderByPaidAtDesc(
            UUID lichdatId, LoaiGiaoDich thanhtoanType, TrangThaiThanhToan status);

    @Query("""
            select t from ThanhToanJpaEntity t
            where t.paidAt >= :startOfDay and t.paidAt < :endOfDay
            order by t.paidAt desc
            """)
    List<ThanhToanJpaEntity> findByPaidAtBetween(
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay);

    List<ThanhToanJpaEntity> findByLichdatIdOrderByPaidAtDesc(UUID lichdatId);
}


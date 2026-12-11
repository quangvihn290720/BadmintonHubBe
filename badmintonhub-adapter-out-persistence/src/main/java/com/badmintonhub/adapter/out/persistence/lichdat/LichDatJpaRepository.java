package com.badmintonhub.adapter.out.persistence.lichdat;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

interface LichDatJpaRepository extends JpaRepository<LichDatJpaEntity, UUID> {

    @Query("""
            select count(b) > 0
            from LichDatJpaEntity b
            where b.loaisanId = :loaisanId
              and b.status in :activeStatuses
              and b.startTime < :endTime
              and :startTime < b.endTime
            """)
    boolean existsActiveOverlap(
            @Param("loaisanId") UUID loaisanId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("activeStatuses") Collection<TrangThaiLichDat> activeStatuses
    );

    @Query("""
            select count(b) > 0
            from LichDatJpaEntity b
            where b.loaisanId = :loaisanId
              and b.id <> :excludeLichDatId
              and b.status in :activeStatuses
              and b.startTime < :endTime
              and :startTime < b.endTime
            """)
    boolean existsActiveOverlapExcluding(
            @Param("loaisanId") UUID loaisanId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("excludeLichDatId") UUID excludeLichDatId,
            @Param("activeStatuses") Collection<TrangThaiLichDat> activeStatuses
    );

    List<LichDatJpaEntity> findTop100ByStatusAndCreatedAtBeforeOrderByCreatedAtAsc(TrangThaiLichDat status,
                                                                                   LocalDateTime cutoff);
}

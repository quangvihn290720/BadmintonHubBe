package com.badmintonhub.adapter.out.persistence.booking;

import com.badmintonhub.domain.booking.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.UUID;

interface BookingJpaRepository extends JpaRepository<BookingJpaEntity, UUID> {

    @Query("""
            select count(b) > 0
            from BookingJpaEntity b
            where b.courtId = :courtId
              and b.status in :activeStatuses
              and b.startTime < :endTime
              and :startTime < b.endTime
            """)
    boolean existsActiveOverlap(
            @Param("courtId") UUID courtId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("activeStatuses") Collection<BookingStatus> activeStatuses
    );
}

package com.badmintonhub.adapter.out.persistence.audit;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

interface AuditLogJpaRepository extends JpaRepository<AuditLogJpaEntity, UUID> {

    @Query("""
            select a from AuditLogJpaEntity a
            order by a.createdAt desc
            """)
    List<AuditLogJpaEntity> findRecent(Pageable pageable);
}

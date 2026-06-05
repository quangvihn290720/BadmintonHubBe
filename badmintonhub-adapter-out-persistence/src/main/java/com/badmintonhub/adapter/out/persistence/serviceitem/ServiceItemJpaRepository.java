package com.badmintonhub.adapter.out.persistence.serviceitem;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

interface ServiceItemJpaRepository extends JpaRepository<ServiceItemJpaEntity, UUID> {

    @Modifying
    @Query("""
            update ServiceItemJpaEntity item
            set item.stockQuantity = item.stockQuantity - :quantity
            where item.id = :id
              and item.stockQuantity >= :quantity
            """)
    int decreaseStockIfEnough(@Param("id") UUID id, @Param("quantity") int quantity);
}

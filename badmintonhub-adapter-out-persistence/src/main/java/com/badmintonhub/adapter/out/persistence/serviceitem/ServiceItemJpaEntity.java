package com.badmintonhub.adapter.out.persistence.serviceitem;

import com.badmintonhub.domain.serviceitem.ServiceItemStatus;
import com.badmintonhub.domain.serviceitem.ServiceItemType;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "service_items")
class ServiceItemJpaEntity {

    @Id
    private UUID id;
    @Column(name = "name", nullable = false, length = 100)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private ServiceItemType type;
    @Column(name = "price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;
    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ServiceItemStatus status;

    UUID getId() { return id; }
    String getName() { return name; }
    ServiceItemType getType() { return type; }
    BigDecimal getPrice() { return price; }
    int getStockQuantity() { return stockQuantity; }
    ServiceItemStatus getStatus() { return status; }
}

package com.badmintonhub.adapter.out.persistence.dichvu;

import com.badmintonhub.domain.dichvu.TrangThaiDichVu;
import com.badmintonhub.domain.dichvu.LoaiDichVu;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "dich_vu")
class DichVuJpaEntity {

    @Id
    private UUID id;
    @Column(name = "name", nullable = false, length = 100)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private LoaiDichVu type;
    @Column(name = "price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;
    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private TrangThaiDichVu status;

    UUID getId() {
        return id;
    }

    String getName() {
        return name;
    }

    LoaiDichVu getType() {
        return type;
    }

    BigDecimal getPrice() {
        return price;
    }

    int getStockQuantity() {
        return stockQuantity;
    }

    TrangThaiDichVu getStatus() {
        return status;
    }
}



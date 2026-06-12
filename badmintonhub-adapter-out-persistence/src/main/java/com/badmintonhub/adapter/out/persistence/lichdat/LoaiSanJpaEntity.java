package com.badmintonhub.adapter.out.persistence.lichdat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "loaisans")
class LoaiSanJpaEntity {

    @Id
    private UUID id;

    @Column(name = "code", nullable = false, unique = true, length = 20)
    private String code;

    @Column(name = "base_price_per_hour", nullable = false, precision = 12, scale = 2)
    private BigDecimal basePricePerHour;

    @Column(name = "location_note", length = 100)
    private String locationNote;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    String getCode() {
        return code;
    }

    BigDecimal getBasePricePerHour() {
        return basePricePerHour;
    }
}


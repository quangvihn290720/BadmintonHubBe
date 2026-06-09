package com.badmintonhub.adapter.out.persistence.chitietdichvu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "chi_tiet_dich_vu")
class ChiTietDichVuJpaEntity {

    @Id
    private UUID id;
    @Column(name = "lichdat_id", nullable = false)
    private UUID lichdatId;
    @Column(name = "dich_vu_id", nullable = false)
    private UUID dichVuId;
    @Column(name = "quantity", nullable = false)
    private int quantity;
    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;
    @Column(name = "note", length = 255)
    private String note;

    void setId(UUID id) {
        this.id = id;
    }

    void setLichDatId(UUID lichdatId) {
        this.lichdatId = lichdatId;
    }

    void setDichVuId(UUID dichVuId) {
        this.dichVuId = dichVuId;
    }

    void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    void setNote(String note) {
        this.note = note;
    }
}


package com.badmintonhub.adapter.out.persistence.thanhtoan;

import com.badmintonhub.domain.thanhtoan.PhuongThuc;
import com.badmintonhub.domain.thanhtoan.TrangThaiThanhToan;
import com.badmintonhub.domain.thanhtoan.LoaiGiaoDich;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "thanhtoans")
class ThanhToanJpaEntity {

    @Id
    private UUID id;
    @Column(name = "lichdat_id", nullable = false)
    private UUID lichdatId;
    @Column(name = "nhanvien_id", nullable = false)
    private UUID nhanvienId;
    @Enumerated(EnumType.STRING)
    @Column(name = "thanhtoan_type", nullable = false, length = 30)
    private LoaiGiaoDich thanhtoanType;
    @Enumerated(EnumType.STRING)
    @Column(name = "thanhtoan_method", nullable = false, length = 30)
    private PhuongThuc thanhtoanMethod;
    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    @Column(name = "transaction_code", length = 100)
    private String transactionCode;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private TrangThaiThanhToan status;
    @Column(name = "paid_at", nullable = false)
    private LocalDateTime paidAt;

    void setId(UUID id) {
        this.id = id;
    }

    void setLichDatId(UUID lichdatId) {
        this.lichdatId = lichdatId;
    }

    void setNhanVienId(UUID nhanvienId) {
        this.nhanvienId = nhanvienId;
    }

    void setLoaiGiaoDich(LoaiGiaoDich thanhtoanType) {
        this.thanhtoanType = thanhtoanType;
    }

    void setPhuongThuc(PhuongThuc thanhtoanMethod) {
        this.thanhtoanMethod = thanhtoanMethod;
    }

    void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    void setTransactionCode(String transactionCode) {
        this.transactionCode = transactionCode;
    }

    void setStatus(TrangThaiThanhToan status) {
        this.status = status;
    }

    void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    UUID getId() {
        return id;
    }

    UUID getLichDatId() {
        return lichdatId;
    }

    UUID getNhanVienId() {
        return nhanvienId;
    }

    LoaiGiaoDich getThanhtoanType() {
        return thanhtoanType;
    }

    PhuongThuc getThanhtoanMethod() {
        return thanhtoanMethod;
    }

    BigDecimal getAmount() {
        return amount;
    }

    String getTransactionCode() {
        return transactionCode;
    }

    TrangThaiThanhToan getStatus() {
        return status;
    }

    LocalDateTime getPaidAt() {
        return paidAt;
    }
}



package com.badmintonhub.adapter.out.persistence.lichdat;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "lichdats")
class LichDatJpaEntity {

    @Id
    private UUID id;

    @Column(name = "lichdat_code", nullable = false, unique = true, length = 30)
    private String lichdatCode;

    @Column(name = "khachhang_id")
    private UUID khachhangId;

    @Column(name = "nhanvien_id", nullable = false)
    private UUID nhanvienId;

    @Column(name = "loaisan_id", nullable = false)
    private UUID loaisanId;

    @Column(name = "khuyenmai_id")
    private UUID khuyenmaiId;

    @Column(name = "khung_gio_id")
    private UUID khungGioId;

    @Column(name = "he_so_gia_snapshot", nullable = false, precision = 4, scale = 2)
    private BigDecimal heSoGiaSnapshot = BigDecimal.ONE;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "actual_end_time")
    private LocalDateTime actualEndTime;

    @Column(name = "deposit_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal depositAmount;

    @Column(name = "loaisan_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal loaisanAmount;

    @Column(name = "overtime_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal overtimeAmount;

    @Column(name = "service_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal serviceAmount;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount;

    @Column(name = "final_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal finalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private TrangThaiLichDat status;

    @Column(name = "cancelled_reason", length = 255)
    private String cancelledReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    @org.hibernate.annotations.CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    @org.hibernate.annotations.UpdateTimestamp
    private LocalDateTime updatedAt;

    UUID getId() {
        return id;
    }

    void setId(final UUID id) {
        this.id = id;
    }

    String getLichDatCode() {
        return lichdatCode;
    }

    void setLichDatCode(final String lichdatCode) {
        this.lichdatCode = lichdatCode;
    }

    UUID getKhachHangId() {
        return khachhangId;
    }

    void setKhachHangId(final UUID khachhangId) {
        this.khachhangId = khachhangId;
    }

    UUID getNhanVienId() {
        return nhanvienId;
    }

    void setNhanVienId(final UUID nhanvienId) {
        this.nhanvienId = nhanvienId;
    }

    UUID getLoaiSanId() {
        return loaisanId;
    }

    void setLoaiSanId(final UUID loaisanId) {
        this.loaisanId = loaisanId;
    }

    UUID getKhuyenMaiId() {
        return khuyenmaiId;
    }

    void setKhuyenMaiId(final UUID khuyenmaiId) {
        this.khuyenmaiId = khuyenmaiId;
    }

    UUID getKhungGioId() {
        return khungGioId;
    }

    void setKhungGioId(final UUID khungGioId) {
        this.khungGioId = khungGioId;
    }

    BigDecimal getHeSoGiaSnapshot() {
        return heSoGiaSnapshot;
    }

    void setHeSoGiaSnapshot(final BigDecimal heSoGiaSnapshot) {
        this.heSoGiaSnapshot = heSoGiaSnapshot;
    }

    LocalDateTime getStartTime() {
        return startTime;
    }

    void setStartTime(final LocalDateTime startTime) {
        this.startTime = startTime;
    }

    LocalDateTime getEndTime() {
        return endTime;
    }

    LocalDateTime getActualEndTime() {
        return actualEndTime;
    }

    void setEndTime(final LocalDateTime endTime) {
        this.endTime = endTime;
    }

    void setActualEndTime(final LocalDateTime actualEndTime) {
        this.actualEndTime = actualEndTime;
    }

    BigDecimal getDepositAmount() {
        return depositAmount;
    }

    void setDepositAmount(final BigDecimal depositAmount) {
        this.depositAmount = depositAmount;
    }

    void setLoaiSanAmount(final BigDecimal loaisanAmount) {
        this.loaisanAmount = loaisanAmount;
    }

    BigDecimal getLoaiSanAmount() {
        return loaisanAmount;
    }

    void setOvertimeAmount(final BigDecimal overtimeAmount) {
        this.overtimeAmount = overtimeAmount;
    }

    BigDecimal getOvertimeAmount() {
        return overtimeAmount;
    }

    void setServiceAmount(final BigDecimal serviceAmount) {
        this.serviceAmount = serviceAmount;
    }

    BigDecimal getServiceAmount() {
        return serviceAmount;
    }

    void setDiscountAmount(final BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
    }

    BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    void setFinalAmount(final BigDecimal finalAmount) {
        this.finalAmount = finalAmount;
    }

    BigDecimal getFinalAmount() {
        return finalAmount;
    }

    TrangThaiLichDat getStatus() {
        return status;
    }

    void setStatus(final TrangThaiLichDat status) {
        this.status = status;
    }

    void setCancelledReason(final String cancelledReason) {
        this.cancelledReason = cancelledReason;
    }

    String getCancelledReason() {
        return cancelledReason;
    }
}



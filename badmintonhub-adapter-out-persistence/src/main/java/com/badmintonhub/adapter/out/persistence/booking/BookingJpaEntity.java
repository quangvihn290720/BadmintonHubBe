package com.badmintonhub.adapter.out.persistence.booking;

import com.badmintonhub.domain.booking.BookingStatus;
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
@Table(name = "bookings")
class BookingJpaEntity {

    @Id
    private UUID id;

    @Column(name = "booking_code", nullable = false, unique = true, length = 30)
    private String bookingCode;

    @Column(name = "customer_id")
    private UUID customerId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "court_id", nullable = false)
    private UUID courtId;

    @Column(name = "promotion_id")
    private UUID promotionId;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "actual_end_time")
    private LocalDateTime actualEndTime;

    @Column(name = "deposit_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal depositAmount;

    @Column(name = "court_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal courtAmount;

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
    private BookingStatus status;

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

    String getBookingCode() {
        return bookingCode;
    }

    void setBookingCode(final String bookingCode) {
        this.bookingCode = bookingCode;
    }

    UUID getCustomerId() {
        return customerId;
    }

    void setCustomerId(final UUID customerId) {
        this.customerId = customerId;
    }

    UUID getEmployeeId() {
        return employeeId;
    }

    void setEmployeeId(final UUID employeeId) {
        this.employeeId = employeeId;
    }

    UUID getCourtId() {
        return courtId;
    }

    void setCourtId(final UUID courtId) {
        this.courtId = courtId;
    }

    UUID getPromotionId() {
        return promotionId;
    }

    void setPromotionId(final UUID promotionId) {
        this.promotionId = promotionId;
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

    void setCourtAmount(final BigDecimal courtAmount) {
        this.courtAmount = courtAmount;
    }

    BigDecimal getCourtAmount() {
        return courtAmount;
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

    BookingStatus getStatus() {
        return status;
    }

    void setStatus(final BookingStatus status) {
        this.status = status;
    }

    void setCancelledReason(final String cancelledReason) {
        this.cancelledReason = cancelledReason;
    }

    String getCancelledReason() {
        return cancelledReason;
    }
}

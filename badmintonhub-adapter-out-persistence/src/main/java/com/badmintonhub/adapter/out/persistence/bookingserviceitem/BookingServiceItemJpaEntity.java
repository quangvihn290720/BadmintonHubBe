package com.badmintonhub.adapter.out.persistence.bookingserviceitem;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "booking_service_items")
class BookingServiceItemJpaEntity {

    @Id
    private UUID id;
    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;
    @Column(name = "service_item_id", nullable = false)
    private UUID serviceItemId;
    @Column(name = "quantity", nullable = false)
    private int quantity;
    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;
    @Column(name = "note", length = 255)
    private String note;

    void setId(UUID id) { this.id = id; }
    void setBookingId(UUID bookingId) { this.bookingId = bookingId; }
    void setServiceItemId(UUID serviceItemId) { this.serviceItemId = serviceItemId; }
    void setQuantity(int quantity) { this.quantity = quantity; }
    void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    void setNote(String note) { this.note = note; }
}

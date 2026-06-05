package com.badmintonhub.adapter.out.persistence.booking;

import com.badmintonhub.application.booking.port.out.BookingEventPublisher;
import com.badmintonhub.domain.booking.Booking;
import com.badmintonhub.domain.bookingserviceitem.BookingServiceItem;
import com.badmintonhub.domain.payment.Payment;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.UUID;

@Repository
class OutboxBookingEventPublisher implements BookingEventPublisher {

    private static final String AGGREGATE_TYPE = "Booking";
    private static final String PENDING_STATUS = "PENDING";

    private final OutboxEventJpaRepository outboxEventJpaRepository;

    OutboxBookingEventPublisher(final OutboxEventJpaRepository outboxEventJpaRepository) {
        this.outboxEventJpaRepository = outboxEventJpaRepository;
    }

    @Override
    public void publishBookingCreated(final Booking booking) {
        saveBookingEvent(booking, "BookingCreated", toPayload(booking));
    }

    @Override
    public void publishBookingCheckedIn(final Booking booking) {
        saveBookingEvent(booking, "BookingCheckedInEvent", toPayload(booking));
    }

    @Override
    public void publishServiceItemAdded(final Booking booking, final BookingServiceItem item) {
        saveBookingEvent(booking, "BookingServiceItemAddedEvent", """
                {"bookingId":"%s","serviceItemId":"%s","quantity":%d,"unitPrice":%s}
                """.formatted(booking.getId().value(), item.getServiceItemId().value(), item.getQuantity(), item.getUnitPrice().amount()).trim());
    }

    @Override
    public void publishBookingCompleted(final Booking booking) {
        saveBookingEvent(booking, "BookingCompletedEvent", toPayload(booking));
    }

    @Override
    public void publishPromotionApplied(final Booking booking, final String promotionCode) {
        saveBookingEvent(booking, "PromotionAppliedEvent", """
                {"bookingId":"%s","promotionCode":"%s","discountAmount":%s}
                """.formatted(booking.getId().value(), promotionCode, booking.getDiscountAmount().amount()).trim());
    }

    @Override
    public void publishBookingCancelled(final Booking booking) {
        saveBookingEvent(booking, "BookingCancelledEvent", toPayload(booking));
    }

    @Override
    public void publishPaymentCreated(final Payment payment) {
        final OutboxEventJpaEntity event = new OutboxEventJpaEntity();
        event.setId(UUID.randomUUID());
        event.setAggregateType("Payment");
        event.setAggregateId(payment.getId().value());
        event.setEventType("PaymentCreatedEvent");
        event.setPayload("""
                {"paymentId":"%s","bookingId":"%s","type":"%s","amount":%s}
                """.formatted(payment.getId().value(), payment.getBookingId().value(), payment.getType(), payment.getAmount().amount()).trim());
        event.setStatus(PENDING_STATUS);
        event.setCreatedAt(LocalDateTime.now());

        outboxEventJpaRepository.save(event);
    }

    private void saveBookingEvent(final Booking booking, final String eventType, final String payload) {
        final OutboxEventJpaEntity event = new OutboxEventJpaEntity();
        event.setId(UUID.randomUUID());
        event.setAggregateType(AGGREGATE_TYPE);
        event.setAggregateId(booking.getId().value());
        event.setEventType(eventType);
        event.setPayload(payload);
        event.setStatus(PENDING_STATUS);
        event.setCreatedAt(LocalDateTime.now());

        outboxEventJpaRepository.save(event);
    }

    private String toPayload(final Booking booking) {
        return """
                {"bookingId":"%s","bookingCode":"%s","status":"%s"}
                """.formatted(booking.getId().value(), booking.getBookingCode(), booking.getStatus()).trim();
    }
}

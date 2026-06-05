package com.badmintonhub.application.booking.port.out;

import com.badmintonhub.domain.booking.Booking;
import com.badmintonhub.domain.bookingserviceitem.BookingServiceItem;
import com.badmintonhub.domain.payment.Payment;

public interface BookingEventPublisher {

    void publishBookingCreated(Booking booking);

    default void publishBookingCheckedIn(final Booking booking) {
    }

    default void publishServiceItemAdded(final Booking booking, final BookingServiceItem item) {
    }

    default void publishBookingCompleted(final Booking booking) {
    }

    default void publishPromotionApplied(final Booking booking, final String promotionCode) {
    }

    default void publishBookingCancelled(final Booking booking) {
    }

    default void publishPaymentCreated(final Payment payment) {
    }
}

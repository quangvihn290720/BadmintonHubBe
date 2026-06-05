package com.badmintonhub.domain.bookingserviceitem;

import java.util.UUID;

public record BookingServiceItemId(UUID value) {

    public BookingServiceItemId {
        if (value == null) {
            throw new IllegalArgumentException("Booking service item id must not be null");
        }
    }

    public static BookingServiceItemId newId() {
        return new BookingServiceItemId(UUID.randomUUID());
    }
}

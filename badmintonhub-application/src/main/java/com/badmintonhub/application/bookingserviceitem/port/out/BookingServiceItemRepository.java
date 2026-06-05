package com.badmintonhub.application.bookingserviceitem.port.out;

import com.badmintonhub.domain.bookingserviceitem.BookingServiceItem;

public interface BookingServiceItemRepository {

    BookingServiceItem save(BookingServiceItem item);
}

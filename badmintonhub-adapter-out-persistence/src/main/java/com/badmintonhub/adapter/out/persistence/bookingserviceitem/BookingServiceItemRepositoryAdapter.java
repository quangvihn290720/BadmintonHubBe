package com.badmintonhub.adapter.out.persistence.bookingserviceitem;

import com.badmintonhub.application.bookingserviceitem.port.out.BookingServiceItemRepository;
import com.badmintonhub.domain.bookingserviceitem.BookingServiceItem;
import org.springframework.stereotype.Repository;

@Repository
class BookingServiceItemRepositoryAdapter implements BookingServiceItemRepository {

    private final BookingServiceItemJpaRepository repository;

    BookingServiceItemRepositoryAdapter(final BookingServiceItemJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public BookingServiceItem save(final BookingServiceItem item) {
        final BookingServiceItemJpaEntity entity = new BookingServiceItemJpaEntity();
        entity.setId(item.getId().value());
        entity.setBookingId(item.getBookingId().value());
        entity.setServiceItemId(item.getServiceItemId().value());
        entity.setQuantity(item.getQuantity());
        entity.setUnitPrice(item.getUnitPrice().amount());
        entity.setNote(item.getNote());
        repository.save(entity);
        return item;
    }
}

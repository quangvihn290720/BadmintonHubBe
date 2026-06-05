package com.badmintonhub.domain.bookingserviceitem;

import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.serviceitem.ServiceItemId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;

import java.util.Objects;

public class BookingServiceItem {

    private final BookingServiceItemId id;
    private final BookingId bookingId;
    private final ServiceItemId serviceItemId;
    private final int quantity;
    private final Money unitPrice;
    private final String note;

    private BookingServiceItem(
            final BookingServiceItemId id,
            final BookingId bookingId,
            final ServiceItemId serviceItemId,
            final int quantity,
            final Money unitPrice,
            final String note
    ) {
        this.id = Objects.requireNonNull(id);
        this.bookingId = Objects.requireNonNull(bookingId);
        this.serviceItemId = Objects.requireNonNull(serviceItemId);
        if (quantity <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Quantity must be positive");
        }
        this.quantity = quantity;
        this.unitPrice = Objects.requireNonNull(unitPrice);
        this.note = note;
    }

    public static BookingServiceItem create(
            final BookingId bookingId,
            final ServiceItemId serviceItemId,
            final int quantity,
            final Money unitPrice,
            final String note
    ) {
        return new BookingServiceItem(BookingServiceItemId.newId(), bookingId, serviceItemId, quantity, unitPrice, note);
    }

    public Money lineTotal() {
        return unitPrice.multiply(java.math.BigDecimal.valueOf(quantity));
    }

    public BookingServiceItemId getId() {
        return id;
    }

    public BookingId getBookingId() {
        return bookingId;
    }

    public ServiceItemId getServiceItemId() {
        return serviceItemId;
    }

    public int getQuantity() {
        return quantity;
    }

    public Money getUnitPrice() {
        return unitPrice;
    }

    public String getNote() {
        return note;
    }
}

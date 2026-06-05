package com.badmintonhub.adapter.out.persistence.booking;

import com.badmintonhub.domain.booking.Booking;
import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.customer.CustomerId;
import com.badmintonhub.domain.employee.EmployeeId;
import com.badmintonhub.domain.promotion.PromotionId;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;

public class BookingPersistenceMapper {

    BookingJpaEntity toEntity(final Booking booking) {
        final BookingJpaEntity entity = new BookingJpaEntity();
        entity.setId(booking.getId().value());
        entity.setBookingCode(booking.getBookingCode());
        entity.setCustomerId(booking.getCustomerId() == null ? null : booking.getCustomerId().value());
        entity.setEmployeeId(booking.getEmployeeId().value());
        entity.setCourtId(booking.getCourtId().value());
        entity.setPromotionId(booking.getPromotionId() == null ? null : booking.getPromotionId().value());
        entity.setStartTime(booking.getTimeRange().startTime());
        entity.setEndTime(booking.getTimeRange().endTime());
        entity.setActualEndTime(booking.getActualEndTime());
        entity.setDepositAmount(booking.getDepositAmount().amount());
        entity.setCourtAmount(booking.getCourtAmount().amount());
        entity.setOvertimeAmount(booking.getOvertimeAmount().amount());
        entity.setServiceAmount(booking.getServiceAmount().amount());
        entity.setDiscountAmount(booking.getDiscountAmount().amount());
        entity.setFinalAmount(booking.getFinalAmount().amount());
        entity.setStatus(booking.getStatus());
        entity.setCancelledReason(booking.getCancelledReason());
        return entity;
    }

    Booking toDomain(final BookingJpaEntity entity) {
        return Booking.restore(
                new BookingId(entity.getId()),
                entity.getBookingCode(),
                entity.getCustomerId() == null ? null : new CustomerId(entity.getCustomerId()),
                new EmployeeId(entity.getEmployeeId()),
                new CourtId(entity.getCourtId()),
                new TimeRange(entity.getStartTime(), entity.getEndTime()),
                entity.getActualEndTime(),
                Money.of(entity.getDepositAmount()),
                Money.of(entity.getCourtAmount()),
                Money.of(entity.getOvertimeAmount()),
                Money.of(entity.getServiceAmount()),
                Money.of(entity.getDiscountAmount()),
                Money.of(entity.getFinalAmount()),
                entity.getStatus(),
                entity.getCancelledReason(),
                entity.getPromotionId() == null ? null : new PromotionId(entity.getPromotionId())
        );
    }
}

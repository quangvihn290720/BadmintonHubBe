package com.badmintonhub.adapter.out.persistence.booking;

import com.badmintonhub.application.booking.port.out.BookingRepository;
import com.badmintonhub.domain.booking.Booking;
import com.badmintonhub.domain.booking.BookingStatus;
import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.TimeRange;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

@Repository
class BookingRepositoryAdapter implements BookingRepository {

    private static final Set<BookingStatus> ACTIVE_STATUSES = EnumSet.of(
            BookingStatus.PENDING_DEPOSIT,
            BookingStatus.DEPOSITED,
            BookingStatus.PLAYING
    );
    private static final String OVERLAP_CONSTRAINT_NAME = "no_overlapping_booking_per_court";

    private final BookingJpaRepository bookingJpaRepository;
    private final BookingPersistenceMapper mapper;

    BookingRepositoryAdapter(final BookingJpaRepository bookingJpaRepository) {
        this.bookingJpaRepository = bookingJpaRepository;
        this.mapper = new BookingPersistenceMapper();
    }

    @Override
    public boolean existsOverlappingBooking(final CourtId courtId, final TimeRange timeRange) {
        return bookingJpaRepository.existsActiveOverlap(courtId.value(), timeRange.startTime(), timeRange.endTime(), ACTIVE_STATUSES);
    }

    @Override
    public Optional<Booking> findById(final com.badmintonhub.domain.booking.BookingId bookingId) {
        return bookingJpaRepository.findById(bookingId.value()).map(mapper::toDomain);
    }

    @Override
    public Booking save(final Booking booking) {
        try {
            bookingJpaRepository.saveAndFlush(mapper.toEntity(booking));
            return booking;
        } catch (DataIntegrityViolationException exception) {
            if (isOverlapConstraintViolation(exception)) {
                throw new BusinessException(ErrorCode.BOOKING_TIME_CONFLICT, "This court already has a booking in the selected time range");
            }
            throw exception;
        }
    }

    private boolean isOverlapConstraintViolation(final DataIntegrityViolationException exception) {
        Throwable current = exception;
        while (current != null) {
            if (current.getMessage() != null && current.getMessage().contains(OVERLAP_CONSTRAINT_NAME)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}

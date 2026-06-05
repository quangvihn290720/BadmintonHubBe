package com.badmintonhub.adapter.out.persistence.booking;

import com.badmintonhub.domain.booking.Booking;
import com.badmintonhub.domain.booking.BookingStatus;
import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.employee.EmployeeId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BookingPersistenceMapperTest {

    private static final UUID EMPLOYEE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID COURT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final LocalDateTime START_TIME = LocalDateTime.of(2026, 6, 5, 18, 0);
    private static final LocalDateTime END_TIME = LocalDateTime.of(2026, 6, 5, 20, 0);
    private static final String BOOKING_CODE = "BK-20260605-180000000-ABC123";

    @Test
    void toEntityShouldMapDomainBookingFieldsToBookingTableColumns() {
        final Booking booking = Booking.create(
                BOOKING_CODE,
                null,
                new EmployeeId(EMPLOYEE_ID),
                new CourtId(COURT_ID),
                new TimeRange(START_TIME, END_TIME)
        );
        booking.confirmDeposit(Money.of(BigDecimal.valueOf(50000)));

        final BookingJpaEntity entity = new BookingPersistenceMapper().toEntity(booking);

        assertEquals(booking.getId().value(), entity.getId());
        assertEquals(BOOKING_CODE, entity.getBookingCode());
        assertEquals(EMPLOYEE_ID, entity.getEmployeeId());
        assertEquals(COURT_ID, entity.getCourtId());
        assertEquals(START_TIME, entity.getStartTime());
        assertEquals(END_TIME, entity.getEndTime());
        assertEquals(new BigDecimal("50000.00"), entity.getDepositAmount());
        assertEquals(BookingStatus.DEPOSITED, entity.getStatus());
    }

    @Test
    void saveShouldTranslateDatabaseOverlapConstraintViolation() {
        final Booking booking = Booking.create(
                BOOKING_CODE,
                null,
                new EmployeeId(EMPLOYEE_ID),
                new CourtId(COURT_ID),
                new TimeRange(START_TIME, END_TIME)
        );
        final BookingJpaRepository bookingJpaRepository = mock(BookingJpaRepository.class);
        when(bookingJpaRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("no_overlapping_booking_per_court"));

        final BusinessException exception = assertThrows(
                BusinessException.class,
                () -> new BookingRepositoryAdapter(bookingJpaRepository).save(booking)
        );

        assertEquals(ErrorCode.BOOKING_TIME_CONFLICT, exception.getErrorCode());
    }
}

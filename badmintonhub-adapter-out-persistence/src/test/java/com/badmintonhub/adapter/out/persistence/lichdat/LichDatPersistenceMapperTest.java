package com.badmintonhub.adapter.out.persistence.lichdat;

import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LichDatPersistenceMapperTest {

    private static final UUID EMPLOYEE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID COURT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final LocalDateTime START_TIME = LocalDateTime.of(2026, 6, 5, 18, 0);
    private static final LocalDateTime END_TIME = LocalDateTime.of(2026, 6, 5, 20, 0);
    private static final String BOOKING_CODE = "BK-20260605-180000000-ABC123";

    @Test
    void toEntityShouldMapDomainLichDatFieldsToLichDatTableColumns() {
        final LichDat lichdat = LichDat.create(
                BOOKING_CODE,
                null,
                new NhanVienId(EMPLOYEE_ID),
                new LoaiSanId(COURT_ID),
                new TimeRange(START_TIME, END_TIME)
        );
        lichdat.confirmDeposit(Money.of(BigDecimal.valueOf(50000)));

        final LichDatJpaEntity entity = new LichDatPersistenceMapper().toEntity(lichdat);

        assertEquals(lichdat.getId().value(), entity.getId());
        assertEquals(BOOKING_CODE, entity.getLichDatCode());
        assertEquals(EMPLOYEE_ID, entity.getNhanVienId());
        assertEquals(COURT_ID, entity.getLoaiSanId());
        assertEquals(START_TIME, entity.getStartTime());
        assertEquals(END_TIME, entity.getEndTime());
        assertEquals(new BigDecimal("50000.00"), entity.getDepositAmount());
        assertEquals(TrangThaiLichDat.DA_COC, entity.getStatus());
    }

    @Test
    void saveShouldTranslateDatabaseOverlapConstraintViolation() {
        final LichDat lichdat = LichDat.create(
                BOOKING_CODE,
                null,
                new NhanVienId(EMPLOYEE_ID),
                new LoaiSanId(COURT_ID),
                new TimeRange(START_TIME, END_TIME)
        );
        final LichDatJpaRepository lichdatJpaRepository = mock(LichDatJpaRepository.class);
        when(lichdatJpaRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException(
                "no_overlapping_lichdat_per_loaisan"));

        final BusinessException exception = assertThrows(
                BusinessException.class,
                () -> new LichDatRepositoryAdapter(lichdatJpaRepository, mock(EntityManager.class)).save(lichdat)
        );

        assertEquals(ErrorCode.BOOKING_TIME_CONFLICT, exception.getErrorCode());
    }

    @Test
    void saveShouldTranslateDeadlockBetweenCompetingSchedules() {
        final LichDat lichdat = LichDat.create(
                BOOKING_CODE,
                null,
                new NhanVienId(EMPLOYEE_ID),
                new LoaiSanId(COURT_ID),
                new TimeRange(START_TIME, END_TIME)
        );
        final LichDatJpaRepository lichdatJpaRepository = mock(LichDatJpaRepository.class);
        when(lichdatJpaRepository.saveAndFlush(any())).thenThrow(new CannotAcquireLockException("deadlock detected"));

        final BusinessException exception = assertThrows(
                BusinessException.class,
                () -> new LichDatRepositoryAdapter(lichdatJpaRepository, mock(EntityManager.class)).save(lichdat)
        );

        assertEquals(ErrorCode.BOOKING_TIME_CONFLICT, exception.getErrorCode());
    }
}

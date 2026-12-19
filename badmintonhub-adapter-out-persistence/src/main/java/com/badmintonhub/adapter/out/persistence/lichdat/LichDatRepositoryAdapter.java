package com.badmintonhub.adapter.out.persistence.lichdat;

import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.TimeRange;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
class LichDatRepositoryAdapter implements LichDatRepository {

    private static final Set<TrangThaiLichDat> ACTIVE_STATUSES = EnumSet.of(
            TrangThaiLichDat.CHO_COC,
            TrangThaiLichDat.DA_COC,
            TrangThaiLichDat.DANG_CHOI
    );
    private static final String OVERLAP_CONSTRAINT_NAME = "no_overlapping_lichdat_per_loaisan";

    private final LichDatJpaRepository lichdatJpaRepository;
    private final EntityManager entityManager;
    private final LichDatPersistenceMapper mapper;

    LichDatRepositoryAdapter(final LichDatJpaRepository lichdatJpaRepository, final EntityManager entityManager) {
        this.lichdatJpaRepository = lichdatJpaRepository;
        this.entityManager = entityManager;
        this.mapper = new LichDatPersistenceMapper();
    }

    @Override
    public boolean existsOverlappingLichDat(final LoaiSanId loaisanId, final TimeRange timeRange) {
        return lichdatJpaRepository.existsActiveOverlap(loaisanId.value(),
                timeRange.startTime(),
                timeRange.endTime(),
                ACTIVE_STATUSES);
    }

    @Override
    public boolean existsOverlappingLichDatExcluding(final LoaiSanId loaisanId, final TimeRange timeRange,
                                                     final com.badmintonhub.domain.lichdat.LichDatId excludeLichDatId) {
        return lichdatJpaRepository.existsActiveOverlapExcluding(
                loaisanId.value(), timeRange.startTime(), timeRange.endTime(),
                excludeLichDatId.value(), ACTIVE_STATUSES);
    }

    @Override
    public Optional<LichDat> findById(final com.badmintonhub.domain.lichdat.LichDatId lichdatId) {
        return lichdatJpaRepository.findById(lichdatId.value()).map(mapper::toDomain);
    }

    @Override
    public Optional<LichDat> findByIdForUpdate(final com.badmintonhub.domain.lichdat.LichDatId lichdatId) {
        final LichDatJpaEntity entity = entityManager.find(LichDatJpaEntity.class, lichdatId.value());
        if (entity == null) {
            return Optional.empty();
        }
        // refresh (không chỉ lock): nếu đơn đã được đọc trước đó trong transaction thì bản trong bộ nhớ có thể đã cũ.
        entityManager.refresh(entity, LockModeType.PESSIMISTIC_WRITE);
        return Optional.of(mapper.toDomain(entity));
    }

    @Override
    public LichDat save(final LichDat lichdat) {
        try {
            lichdatJpaRepository.saveAndFlush(mapper.toEntity(lichdat));
            return lichdat;
        } catch (CannotAcquireLockException exception) {
            // Hai đơn cùng chen vào một khung giờ: PostgreSQL phát hiện deadlock khi kiểm ràng buộc EXCLUDE.
            throw new BusinessException(ErrorCode.BOOKING_TIME_CONFLICT,
                    "This loaisan is being booked by another request");
        } catch (DataIntegrityViolationException exception) {
            if (isOverlapConstraintViolation(exception)) {
                throw new BusinessException(ErrorCode.BOOKING_TIME_CONFLICT,
                        "This loaisan already has a lichdat in the selected time range");
            }
            throw exception;
        }
    }

    @Override
    public List<LichDat> findAwaitingDepositCreatedBefore(final LocalDateTime cutoff) {
        return lichdatJpaRepository
                .findTop100ByStatusAndCreatedAtBeforeOrderByCreatedAtAsc(TrangThaiLichDat.CHO_COC, cutoff)
                .stream()
                .map(mapper::toDomain)
                .toList();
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



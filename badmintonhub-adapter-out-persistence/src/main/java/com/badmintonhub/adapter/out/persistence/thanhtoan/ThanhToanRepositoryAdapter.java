package com.badmintonhub.adapter.out.persistence.thanhtoan;

import com.badmintonhub.application.thanhtoan.port.out.ThanhToanRepository;
import com.badmintonhub.application.thanhtoan.result.ThanhToanSummaryResult;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.thanhtoan.LoaiGiaoDich;
import com.badmintonhub.domain.thanhtoan.ThanhToan;
import com.badmintonhub.domain.thanhtoan.ThanhToanId;
import com.badmintonhub.domain.thanhtoan.TrangThaiThanhToan;
import com.badmintonhub.domain.shared.Money;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
class ThanhToanRepositoryAdapter implements ThanhToanRepository {

    private final ThanhToanJpaRepository repository;

    ThanhToanRepositoryAdapter(final ThanhToanJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public ThanhToan save(final ThanhToan thanhtoan) {
        final ThanhToanJpaEntity entity = new ThanhToanJpaEntity();
        entity.setId(thanhtoan.getId().value());
        entity.setLichDatId(thanhtoan.getLichDatId().value());
        entity.setNhanVienId(thanhtoan.getNhanVienId().value());
        entity.setLoaiGiaoDich(thanhtoan.getType());
        entity.setPhuongThuc(thanhtoan.getMethod());
        entity.setAmount(thanhtoan.getAmount().amount());
        entity.setTransactionCode(thanhtoan.getTransactionCode());
        entity.setStatus(thanhtoan.getStatus());
        entity.setPaidAt(thanhtoan.getPaidAt());
        repository.save(entity);
        return thanhtoan;
    }

    @Override
    public boolean existsSuccessfulByLichDatIdAndType(final LichDatId lichdatId, final LoaiGiaoDich type) {
        return repository.existsByLichdatIdAndThanhtoanTypeAndStatus(
                lichdatId.value(), type, TrangThaiThanhToan.SUCCESS);
    }

    @Override
    public Optional<ThanhToan> findSuccessfulByLichDatIdAndType(final LichDatId lichdatId, final LoaiGiaoDich type) {
        return repository.findFirstByLichdatIdAndThanhtoanTypeAndStatusOrderByPaidAtDesc(
                        lichdatId.value(), type, TrangThaiThanhToan.SUCCESS)
                .map(this::toDomain);
    }

    @Override
    public List<ThanhToanSummaryResult> listByDate(final LocalDate date) {
        return repository.findByPaidAtBetween(date.atStartOfDay(), date.plusDays(1).atStartOfDay())
                .stream()
                .map(this::toSummary)
                .toList();
    }

    @Override
    public List<ThanhToanSummaryResult> listByLichDatId(final LichDatId lichdatId) {
        return repository.findByLichdatIdOrderByPaidAtDesc(lichdatId.value())
                .stream()
                .map(this::toSummary)
                .toList();
    }

    private ThanhToanSummaryResult toSummary(final ThanhToanJpaEntity entity) {
        return new ThanhToanSummaryResult(
                entity.getId(),
                entity.getLichDatId(),
                entity.getThanhtoanType().name(),
                entity.getThanhtoanMethod().name(),
                entity.getAmount(),
                entity.getStatus().name(),
                entity.getPaidAt()
        );
    }

    private ThanhToan toDomain(final ThanhToanJpaEntity entity) {
        return ThanhToan.restore(
                new ThanhToanId(entity.getId()),
                new LichDatId(entity.getLichDatId()),
                new NhanVienId(entity.getNhanVienId()),
                entity.getThanhtoanType(),
                entity.getThanhtoanMethod(),
                Money.of(entity.getAmount()),
                entity.getTransactionCode(),
                entity.getStatus(),
                entity.getPaidAt()
        );
    }
}

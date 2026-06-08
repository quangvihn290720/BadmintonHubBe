package com.badmintonhub.adapter.out.persistence.thanhtoan;

import com.badmintonhub.application.thanhtoan.port.out.ThanhToanRepository;
import com.badmintonhub.domain.thanhtoan.ThanhToan;
import org.springframework.stereotype.Repository;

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
}



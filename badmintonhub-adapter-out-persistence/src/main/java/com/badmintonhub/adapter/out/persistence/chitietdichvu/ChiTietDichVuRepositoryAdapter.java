package com.badmintonhub.adapter.out.persistence.chitietdichvu;

import com.badmintonhub.application.chitietdichvu.port.out.ChiTietDichVuRepository;
import com.badmintonhub.domain.chitietdichvu.ChiTietDichVu;
import org.springframework.stereotype.Repository;

@Repository
class ChiTietDichVuRepositoryAdapter implements ChiTietDichVuRepository {

    private final ChiTietDichVuJpaRepository repository;

    ChiTietDichVuRepositoryAdapter(final ChiTietDichVuJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public ChiTietDichVu save(final ChiTietDichVu item) {
        final ChiTietDichVuJpaEntity entity = new ChiTietDichVuJpaEntity();
        entity.setId(item.getId().value());
        entity.setLichDatId(item.getLichDatId().value());
        entity.setDichVuId(item.getDichVuId().value());
        entity.setQuantity(item.getQuantity());
        entity.setUnitPrice(item.getUnitPrice().amount());
        entity.setNote(item.getNote());
        repository.save(entity);
        return item;
    }
}


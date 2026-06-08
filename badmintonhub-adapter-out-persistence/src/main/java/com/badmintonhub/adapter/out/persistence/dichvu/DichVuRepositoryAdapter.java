package com.badmintonhub.adapter.out.persistence.dichvu;

import com.badmintonhub.application.dichvu.port.out.DichVuRepository;
import com.badmintonhub.domain.dichvu.DichVu;
import com.badmintonhub.domain.dichvu.DichVuId;
import com.badmintonhub.domain.shared.Money;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
class DichVuRepositoryAdapter implements DichVuRepository {

    private final DichVuJpaRepository repository;

    DichVuRepositoryAdapter(final DichVuJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<DichVu> findById(final DichVuId dichVuId) {
        return repository.findById(dichVuId.value())
                .map(entity -> new DichVu(
                        new DichVuId(entity.getId()),
                        entity.getName(),
                        entity.getType(),
                        Money.of(entity.getPrice()),
                        entity.getStockQuantity(),
                        entity.getStatus()
                ));
    }

    @Override
    @Transactional
    public boolean decreaseStockIfEnough(final DichVuId dichVuId, final int quantity) {
        return repository.decreaseStockIfEnough(dichVuId.value(), quantity) == 1;
    }
}


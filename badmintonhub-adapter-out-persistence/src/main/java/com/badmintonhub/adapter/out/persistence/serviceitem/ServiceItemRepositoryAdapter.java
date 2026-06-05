package com.badmintonhub.adapter.out.persistence.serviceitem;

import com.badmintonhub.application.serviceitem.port.out.ServiceItemRepository;
import com.badmintonhub.domain.serviceitem.ServiceItem;
import com.badmintonhub.domain.serviceitem.ServiceItemId;
import com.badmintonhub.domain.shared.Money;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
class ServiceItemRepositoryAdapter implements ServiceItemRepository {

    private final ServiceItemJpaRepository repository;

    ServiceItemRepositoryAdapter(final ServiceItemJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<ServiceItem> findById(final ServiceItemId serviceItemId) {
        return repository.findById(serviceItemId.value())
                .map(entity -> new ServiceItem(
                        new ServiceItemId(entity.getId()),
                        entity.getName(),
                        entity.getType(),
                        Money.of(entity.getPrice()),
                        entity.getStockQuantity(),
                        entity.getStatus()
                ));
    }

    @Override
    @Transactional
    public boolean decreaseStockIfEnough(final ServiceItemId serviceItemId, final int quantity) {
        return repository.decreaseStockIfEnough(serviceItemId.value(), quantity) == 1;
    }
}

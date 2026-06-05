package com.badmintonhub.application.serviceitem.port.out;

import com.badmintonhub.domain.serviceitem.ServiceItem;
import com.badmintonhub.domain.serviceitem.ServiceItemId;

import java.util.Optional;

public interface ServiceItemRepository {

    Optional<ServiceItem> findById(ServiceItemId serviceItemId);

    boolean decreaseStockIfEnough(ServiceItemId serviceItemId, int quantity);
}

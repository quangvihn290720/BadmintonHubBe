package com.badmintonhub.domain.serviceitem;

import java.util.UUID;

public record ServiceItemId(UUID value) {

    public ServiceItemId {
        if (value == null) {
            throw new IllegalArgumentException("Service item id must not be null");
        }
    }
}

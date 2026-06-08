package com.badmintonhub.domain.dichvu;

import java.util.UUID;

public record DichVuId(UUID value) {

    public DichVuId {
        if (value == null) {
            throw new IllegalArgumentException("Service item id must not be null");
        }
    }
}


package com.badmintonhub.domain.thanhtoan;

import java.util.UUID;

public record ThanhToanId(UUID value) {

    public ThanhToanId {
        if (value == null) {
            throw new IllegalArgumentException("ThanhToan id must not be null");
        }
    }

    public static ThanhToanId newId() {
        return new ThanhToanId(UUID.randomUUID());
    }
}


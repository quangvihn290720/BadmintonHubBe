package com.badmintonhub.domain.chitietdichvu;

import java.util.UUID;

public record ChiTietDichVuId(UUID value) {

    public ChiTietDichVuId {
        if (value == null) {
            throw new IllegalArgumentException("LichDat service item id must not be null");
        }
    }

    public static ChiTietDichVuId newId() {
        return new ChiTietDichVuId(UUID.randomUUID());
    }
}


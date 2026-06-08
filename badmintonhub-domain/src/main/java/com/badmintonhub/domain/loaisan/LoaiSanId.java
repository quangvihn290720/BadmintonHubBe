package com.badmintonhub.domain.loaisan;

import java.util.UUID;

public record LoaiSanId(UUID value) {

    public static LoaiSanId newId() {
        return new LoaiSanId(UUID.randomUUID());
    }
}


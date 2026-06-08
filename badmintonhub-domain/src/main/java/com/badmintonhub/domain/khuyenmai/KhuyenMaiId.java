package com.badmintonhub.domain.khuyenmai;

import java.util.UUID;

public record KhuyenMaiId(UUID value) {
    public KhuyenMaiId {
        if (value == null) {
            throw new IllegalArgumentException("KhuyenMai id must not be null");
        }
    }
}


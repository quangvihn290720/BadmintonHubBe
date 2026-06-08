package com.badmintonhub.domain.lichdat;

import java.util.UUID;

public record LichDatId(UUID value) {

    public static LichDatId newId() {
        return new LichDatId(UUID.randomUUID());
    }
}

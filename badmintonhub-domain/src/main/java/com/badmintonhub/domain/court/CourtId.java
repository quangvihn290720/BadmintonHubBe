package com.badmintonhub.domain.court;

import java.util.UUID;

public record CourtId(UUID value) {

    public static CourtId newId() {
        return new CourtId(UUID.randomUUID());
    }
}

package com.badmintonhub.adapter.in.web.lichdat;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.UUID;

public record RescheduleLichDatRequest(@NotNull UUID loaisanId, @NotNull LocalDateTime startTime,
                                       @NotNull LocalDateTime endTime) {
}

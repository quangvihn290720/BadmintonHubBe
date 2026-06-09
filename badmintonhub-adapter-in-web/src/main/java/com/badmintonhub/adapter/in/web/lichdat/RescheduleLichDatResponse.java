package com.badmintonhub.adapter.in.web.lichdat;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;

import java.time.LocalDateTime;
import java.util.UUID;

public record RescheduleLichDatResponse(UUID lichdatId, String lichdatCode, UUID loaisanId, LocalDateTime startTime,
                                        LocalDateTime endTime, TrangThaiLichDat status) {
}

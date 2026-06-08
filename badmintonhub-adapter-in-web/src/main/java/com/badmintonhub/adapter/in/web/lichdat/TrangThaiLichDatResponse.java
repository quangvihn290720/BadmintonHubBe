package com.badmintonhub.adapter.in.web.lichdat;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;

import java.util.UUID;

public record TrangThaiLichDatResponse(
        UUID lichdatId,
        String lichdatCode,
        TrangThaiLichDat status
) {
}



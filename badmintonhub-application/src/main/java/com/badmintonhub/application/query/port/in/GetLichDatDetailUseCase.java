package com.badmintonhub.application.query.port.in;

import com.badmintonhub.application.query.result.LichDatDetailResult;

import java.util.UUID;

public interface GetLichDatDetailUseCase {
    LichDatDetailResult getLichDatDetail(UUID lichdatId);
}


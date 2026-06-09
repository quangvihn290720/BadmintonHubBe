package com.badmintonhub.application.lichdat.port.out;

import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.shared.TimeRange;

import java.util.Optional;

public interface LichDatRepository {

    boolean existsOverlappingLichDat(LoaiSanId loaisanId, TimeRange timeRange);

    boolean existsOverlappingLichDatExcluding(LoaiSanId loaisanId, TimeRange timeRange, LichDatId excludeLichDatId);

    Optional<LichDat> findById(LichDatId lichdatId);

    LichDat save(LichDat lichdat);
}


package com.badmintonhub.application.thanhtoan.port.out;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.thanhtoan.LoaiGiaoDich;
import com.badmintonhub.domain.thanhtoan.ThanhToan;

import java.util.Optional;

public interface ThanhToanRepository {

    ThanhToan save(ThanhToan thanhtoan);

    boolean existsSuccessfulByLichDatIdAndType(LichDatId lichdatId, LoaiGiaoDich type);

    Optional<ThanhToan> findSuccessfulByLichDatIdAndType(LichDatId lichdatId, LoaiGiaoDich type);
}


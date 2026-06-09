package com.badmintonhub.application.thanhtoan.port.out;

import com.badmintonhub.application.thanhtoan.result.ThanhToanSummaryResult;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.thanhtoan.LoaiGiaoDich;
import com.badmintonhub.domain.thanhtoan.ThanhToan;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ThanhToanRepository {

    ThanhToan save(ThanhToan thanhtoan);

    boolean existsSuccessfulByLichDatIdAndType(LichDatId lichdatId, LoaiGiaoDich type);

    Optional<ThanhToan> findSuccessfulByLichDatIdAndType(LichDatId lichdatId, LoaiGiaoDich type);

    List<ThanhToanSummaryResult> listByDate(LocalDate date);

    List<ThanhToanSummaryResult> listByLichDatId(LichDatId lichdatId);
}


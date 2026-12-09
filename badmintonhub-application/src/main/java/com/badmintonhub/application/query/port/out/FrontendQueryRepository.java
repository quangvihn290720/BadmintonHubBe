package com.badmintonhub.application.query.port.out;

import com.badmintonhub.application.query.result.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FrontendQueryRepository {
    List<LoaiSanSummaryResult> listLoaiSans();

    List<DichVuSummaryResult> listDichVus();

    List<KhuyenMaiSummaryResult> listAvailableKhuyenMais();

    Optional<LichDatDetailResult> findLichDatDetail(UUID lichdatId);

    List<ScheduleLichDatResult> schedule(LocalDate date);

    List<ScheduleLichDatResult> listLichDatsByKhachHang(UUID khachhangId);
}


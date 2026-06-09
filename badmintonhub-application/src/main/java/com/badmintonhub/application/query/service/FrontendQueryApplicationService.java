package com.badmintonhub.application.query.service;

import com.badmintonhub.application.query.port.in.*;
import com.badmintonhub.application.query.port.out.FrontendQueryRepository;
import com.badmintonhub.application.query.result.*;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class FrontendQueryApplicationService implements ListLoaiSansUseCase, ListDichVusUseCase,
        ListAvailableKhuyenMaisUseCase, GetLichDatDetailUseCase, GetScheduleUseCase, GetCustomerLichDatsUseCase {

    private final FrontendQueryRepository repository;

    public FrontendQueryApplicationService(final FrontendQueryRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<LoaiSanSummaryResult> listLoaiSans() {
        return repository.listLoaiSans();
    }

    @Override
    public List<DichVuSummaryResult> listDichVus() {
        return repository.listDichVus();
    }

    @Override
    public List<KhuyenMaiSummaryResult> listAvailableKhuyenMais() {
        return repository.listAvailableKhuyenMais();
    }

    @Override
    public LichDatDetailResult getLichDatDetail(final UUID lichdatId) {
        return repository.findLichDatDetail(lichdatId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "LichDat not found"));
    }

    @Override
    public List<ScheduleLichDatResult> getSchedule(final LocalDate date) {
        return repository.schedule(date);
    }

    @Override
    public List<ScheduleLichDatResult> getLichDatsByKhachHang(final UUID khachhangId) {
        return repository.listLichDatsByKhachHang(khachhangId);
    }
}


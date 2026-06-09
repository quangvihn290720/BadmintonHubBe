package com.badmintonhub.application.thanhtoan.service;

import com.badmintonhub.application.thanhtoan.port.in.ListThanhToansUseCase;
import com.badmintonhub.application.thanhtoan.port.out.ThanhToanRepository;
import com.badmintonhub.application.thanhtoan.result.ThanhToanSummaryResult;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class ThanhToanQueryApplicationService implements ListThanhToansUseCase {

    private final ThanhToanRepository thanhtoanRepository;

    public ThanhToanQueryApplicationService(final ThanhToanRepository thanhtoanRepository) {
        this.thanhtoanRepository = Objects.requireNonNull(thanhtoanRepository);
    }

    @Override
    public List<ThanhToanSummaryResult> listByDate(final LocalDate date) {
        if (date == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Date is required");
        }
        return thanhtoanRepository.listByDate(date);
    }

    @Override
    public List<ThanhToanSummaryResult> listByLichDatId(final UUID lichdatId) {
        if (lichdatId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "LichDat id is required");
        }
        return thanhtoanRepository.listByLichDatId(new LichDatId(lichdatId));
    }
}

package com.badmintonhub.application.thanhtoan.port.in;

import com.badmintonhub.application.thanhtoan.result.ThanhToanSummaryResult;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ListThanhToansUseCase {

    List<ThanhToanSummaryResult> listByDate(LocalDate date);

    List<ThanhToanSummaryResult> listByLichDatId(UUID lichdatId);
}

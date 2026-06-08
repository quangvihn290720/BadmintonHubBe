package com.badmintonhub.application.query.port.in;

import com.badmintonhub.application.query.result.DichVuSummaryResult;

import java.util.List;

public interface ListDichVusUseCase {
    List<DichVuSummaryResult> listDichVus();
}


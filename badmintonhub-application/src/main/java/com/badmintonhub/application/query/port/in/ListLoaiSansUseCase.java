package com.badmintonhub.application.query.port.in;

import com.badmintonhub.application.query.result.LoaiSanSummaryResult;

import java.util.List;

public interface ListLoaiSansUseCase {
    List<LoaiSanSummaryResult> listLoaiSans();
}


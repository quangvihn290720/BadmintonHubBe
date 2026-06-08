package com.badmintonhub.application.query.port.in;

import com.badmintonhub.application.query.result.KhuyenMaiSummaryResult;

import java.util.List;

public interface ListAvailableKhuyenMaisUseCase {
    List<KhuyenMaiSummaryResult> listAvailableKhuyenMais();
}


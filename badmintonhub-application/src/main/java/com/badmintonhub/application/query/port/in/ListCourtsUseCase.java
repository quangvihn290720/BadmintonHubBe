package com.badmintonhub.application.query.port.in;

import com.badmintonhub.application.query.result.CourtSummaryResult;

import java.util.List;

public interface ListCourtsUseCase {
    List<CourtSummaryResult> listCourts();
}

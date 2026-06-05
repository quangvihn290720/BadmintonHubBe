package com.badmintonhub.application.query.port.in;

import com.badmintonhub.application.query.result.PromotionSummaryResult;

import java.util.List;

public interface ListAvailablePromotionsUseCase {
    List<PromotionSummaryResult> listAvailablePromotions();
}

package com.badmintonhub.application.booking.port.in;

import com.badmintonhub.application.booking.command.ApplyPromotionCommand;
import com.badmintonhub.application.booking.result.ApplyPromotionResult;

public interface ApplyPromotionUseCase {
    ApplyPromotionResult applyPromotion(ApplyPromotionCommand command);
}

package com.badmintonhub.application.lichdat.pricing;

import com.badmintonhub.domain.shared.Money;

/**
 * Strategy pattern: mỗi thành phần giá (tiền sân theo khung giờ, phụ thu lố giờ, ...) là một chiến lược độc lập, có thể
 * thay thế/bổ sung mà không sửa {@code LichDatPricingCalculator} (OCP).
 */
@FunctionalInterface
public interface PricingStrategy {

    Money calculate(PricingContext context);
}

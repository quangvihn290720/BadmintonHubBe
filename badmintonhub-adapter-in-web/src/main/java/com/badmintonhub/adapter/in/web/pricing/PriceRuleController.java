package com.badmintonhub.adapter.in.web.pricing;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.pricing.port.in.PriceRuleManagementUseCase;
import com.badmintonhub.application.pricing.result.PriceRuleResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/price-rules")
public class PriceRuleController {

    private final PriceRuleManagementUseCase useCase;

    public PriceRuleController(final PriceRuleManagementUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping
    public ApiResponse<List<PriceRuleResult>> listPriceRules() {
        return ApiResponse.success(useCase.listPriceRules());
    }

    @PostMapping
    public ApiResponse<PriceRuleResult> createPriceRule(@Valid @RequestBody final PriceRuleRequest request) {
        return ApiResponse.success(useCase.createPriceRule(request.name(), request.startTime(), request.endTime(),
                request.multiplier(), request.effectiveFrom(), request.effectiveTo(), request.status()));
    }

    @PutMapping("/{priceRuleId}")
    public ApiResponse<PriceRuleResult> updatePriceRule(@PathVariable final UUID priceRuleId,
                                                        @Valid @RequestBody final PriceRuleRequest request) {
        return ApiResponse.success(useCase.updatePriceRule(priceRuleId, request.name(), request.startTime(),
                request.endTime(), request.multiplier(), request.effectiveFrom(), request.effectiveTo(),
                request.status()));
    }

    @PatchMapping("/{priceRuleId}/status")
    public ApiResponse<PriceRuleResult> updateStatus(@PathVariable final UUID priceRuleId,
                                                     @Valid @RequestBody final PriceRuleStatusRequest request) {
        return ApiResponse.success(useCase.updatePriceRuleStatus(priceRuleId, request.status()));
    }
}

record PriceRuleRequest(@NotBlank String name, @NotNull LocalTime startTime, @NotNull LocalTime endTime,
                        @NotNull @DecimalMin("0.01") BigDecimal multiplier,
                        @NotNull LocalDate effectiveFrom, LocalDate effectiveTo, @NotBlank String status) {
}

record PriceRuleStatusRequest(@NotBlank String status) {
}

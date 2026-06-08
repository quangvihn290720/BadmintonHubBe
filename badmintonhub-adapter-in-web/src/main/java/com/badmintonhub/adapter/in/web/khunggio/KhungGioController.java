package com.badmintonhub.adapter.in.web.khunggio;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.khunggio.port.in.KhungGioManagementUseCase;
import com.badmintonhub.application.khunggio.result.KhungGioResult;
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
public class KhungGioController {

    private final KhungGioManagementUseCase useCase;

    public KhungGioController(final KhungGioManagementUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping
    public ApiResponse<List<KhungGioResult>> listKhungGios() {
        return ApiResponse.success(useCase.listKhungGios());
    }

    @PostMapping
    public ApiResponse<KhungGioResult> createKhungGio(@Valid @RequestBody final KhungGioRequest request) {
        return ApiResponse.success(useCase.createKhungGio(request.name(), request.startTime(), request.endTime(),
                request.multiplier(), request.effectiveFrom(), request.effectiveTo(), request.status()));
    }

    @PutMapping("/{khungGioId}")
    public ApiResponse<KhungGioResult> updateKhungGio(@PathVariable final UUID khungGioId,
                                                        @Valid @RequestBody final KhungGioRequest request) {
        return ApiResponse.success(useCase.updateKhungGio(khungGioId, request.name(), request.startTime(),
                request.endTime(), request.multiplier(), request.effectiveFrom(), request.effectiveTo(),
                request.status()));
    }

    @PatchMapping("/{khungGioId}/status")
    public ApiResponse<KhungGioResult> updateStatus(@PathVariable final UUID khungGioId,
                                                     @Valid @RequestBody final KhungGioStatusRequest request) {
        return ApiResponse.success(useCase.updateKhungGioStatus(khungGioId, request.status()));
    }
}

record KhungGioRequest(@NotBlank String name, @NotNull LocalTime startTime, @NotNull LocalTime endTime,
                        @NotNull @DecimalMin("0.01") BigDecimal multiplier,
                        @NotNull LocalDate effectiveFrom, LocalDate effectiveTo, @NotBlank String status) {
}

record KhungGioStatusRequest(@NotBlank String status) {
}


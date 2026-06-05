package com.badmintonhub.adapter.in.web.admin;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.admin.port.in.AdminManagementUseCase;
import com.badmintonhub.application.admin.result.AdminCourtResult;
import com.badmintonhub.application.admin.result.AdminEmployeeResult;
import com.badmintonhub.application.admin.result.AdminPromotionResult;
import com.badmintonhub.application.admin.result.AdminServiceItemResult;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import jakarta.validation.Valid;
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
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminManagementController {

    private final AdminManagementUseCase useCase;

    public AdminManagementController(final AdminManagementUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/courts")
    public ApiResponse<AdminCourtResult> createCourt(@Valid @RequestBody final CourtRequest request,
                                                     final Principal principal) {
        return ApiResponse.success(useCase.createCourt(actorId(principal), request.code(),
                request.basePricePerHour(), request.locationNote(), request.status()));
    }

    @PutMapping("/courts/{courtId}")
    public ApiResponse<AdminCourtResult> updateCourt(@PathVariable final UUID courtId,
                                                     @Valid @RequestBody final CourtRequest request,
                                                     final Principal principal) {
        return ApiResponse.success(useCase.updateCourt(actorId(principal), courtId, request.code(),
                request.basePricePerHour(), request.locationNote(), request.status()));
    }

    @PatchMapping("/courts/{courtId}/status")
    public ApiResponse<AdminCourtResult> updateCourtStatus(@PathVariable final UUID courtId,
                                                           @Valid @RequestBody final StatusRequest request,
                                                           final Principal principal) {
        return ApiResponse.success(useCase.updateCourtStatus(actorId(principal), courtId, request.status()));
    }

    @GetMapping("/courts")
    public ApiResponse<List<AdminCourtResult>> listCourts() {
        return ApiResponse.success(useCase.listCourts());
    }

    @PostMapping("/service-items")
    public ApiResponse<AdminServiceItemResult> createServiceItem(
            @Valid @RequestBody final ServiceItemRequest request, final Principal principal) {
        return ApiResponse.success(useCase.createServiceItem(actorId(principal), request.name(), request.type(),
                request.price(), request.stockQuantity(), request.status()));
    }

    @PutMapping("/service-items/{serviceItemId}")
    public ApiResponse<AdminServiceItemResult> updateServiceItem(@PathVariable final UUID serviceItemId,
                                                                 @Valid @RequestBody final ServiceItemRequest request,
                                                                 final Principal principal) {
        return ApiResponse.success(useCase.updateServiceItem(actorId(principal), serviceItemId, request.name(),
                request.type(), request.price(), request.stockQuantity(), request.status()));
    }

    @PatchMapping("/service-items/{serviceItemId}/stock")
    public ApiResponse<AdminServiceItemResult> adjustServiceItemStock(@PathVariable final UUID serviceItemId,
                                                                      @Valid @RequestBody final StockAdjustmentRequest request,
                                                                      final Principal principal) {
        return ApiResponse.success(useCase.adjustServiceItemStock(actorId(principal), serviceItemId,
                request.adjustment(), request.reason()));
    }

    @PatchMapping("/service-items/{serviceItemId}/status")
    public ApiResponse<AdminServiceItemResult> updateServiceItemStatus(@PathVariable final UUID serviceItemId,
                                                                       @Valid @RequestBody final StatusRequest request,
                                                                       final Principal principal) {
        return ApiResponse.success(useCase.updateServiceItemStatus(actorId(principal), serviceItemId,
                request.status()));
    }

    @GetMapping("/service-items")
    public ApiResponse<List<AdminServiceItemResult>> listServiceItems() {
        return ApiResponse.success(useCase.listServiceItems());
    }

    @PostMapping("/promotions")
    public ApiResponse<AdminPromotionResult> createPromotion(@Valid @RequestBody final PromotionRequest request,
                                                             final Principal principal) {
        return ApiResponse.success(useCase.createPromotion(actorId(principal), request.code(),
                request.discountType(), request.discountValue(), request.remainingQuantity(), request.expiredAt(),
                request.status()));
    }

    @PutMapping("/promotions/{promotionId}")
    public ApiResponse<AdminPromotionResult> updatePromotion(@PathVariable final UUID promotionId,
                                                             @Valid @RequestBody final PromotionRequest request,
                                                             final Principal principal) {
        return ApiResponse.success(useCase.updatePromotion(actorId(principal), promotionId, request.code(),
                request.discountType(), request.discountValue(), request.remainingQuantity(), request.expiredAt(),
                request.status()));
    }

    @PatchMapping("/promotions/{promotionId}/status")
    public ApiResponse<AdminPromotionResult> updatePromotionStatus(@PathVariable final UUID promotionId,
                                                                   @Valid @RequestBody final StatusRequest request,
                                                                   final Principal principal) {
        return ApiResponse.success(useCase.updatePromotionStatus(actorId(principal), promotionId, request.status()));
    }

    @GetMapping("/promotions")
    public ApiResponse<List<AdminPromotionResult>> listPromotions() {
        return ApiResponse.success(useCase.listPromotions());
    }

    @PostMapping("/employees")
    public ApiResponse<AdminEmployeeResult> createEmployee(@Valid @RequestBody final EmployeeRequest request,
                                                           final Principal principal) {
        return ApiResponse.success(useCase.createEmployee(actorId(principal), request.fullName(), request.username(),
                request.password(), request.role(), request.status()));
    }

    @PatchMapping("/employees/{employeeId}/status")
    public ApiResponse<AdminEmployeeResult> updateEmployeeStatus(@PathVariable final UUID employeeId,
                                                                 @Valid @RequestBody final StatusRequest request,
                                                                 final Principal principal) {
        return ApiResponse.success(useCase.updateEmployeeStatus(actorId(principal), employeeId, request.status()));
    }

    @PatchMapping("/employees/{employeeId}/role")
    public ApiResponse<AdminEmployeeResult> updateEmployeeRole(@PathVariable final UUID employeeId,
                                                               @Valid @RequestBody final RoleRequest request,
                                                               final Principal principal) {
        return ApiResponse.success(useCase.updateEmployeeRole(actorId(principal), employeeId, request.role()));
    }

    @GetMapping("/employees")
    public ApiResponse<List<AdminEmployeeResult>> listEmployees() {
        return ApiResponse.success(useCase.listEmployees());
    }

    private UUID actorId(final Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Authenticated employee is required");
        }
        return UUID.fromString(principal.getName());
    }
}

record CourtRequest(@NotBlank String code, @NotNull BigDecimal basePricePerHour, String locationNote,
                    @NotBlank String status) {
}

record ServiceItemRequest(@NotBlank String name, @NotBlank String type, @NotNull BigDecimal price,
                          int stockQuantity, @NotBlank String status) {
}

record PromotionRequest(@NotBlank String code, @NotBlank String discountType, @NotNull BigDecimal discountValue,
                        int remainingQuantity, @NotNull LocalDateTime expiredAt, @NotBlank String status) {
}

record EmployeeRequest(@NotBlank String fullName, @NotBlank String username, @NotBlank String password,
                       @NotBlank String role, @NotBlank String status) {
}

record StatusRequest(@NotBlank String status) {
}

record RoleRequest(@NotBlank String role) {
}

record StockAdjustmentRequest(int adjustment, @NotBlank String reason) {
}

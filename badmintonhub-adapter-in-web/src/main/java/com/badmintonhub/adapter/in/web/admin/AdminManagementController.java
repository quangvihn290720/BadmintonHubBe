package com.badmintonhub.adapter.in.web.admin;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.admin.port.in.AdminManagementUseCase;
import com.badmintonhub.application.admin.result.AdminLoaiSanResult;
import com.badmintonhub.application.admin.result.AdminNhanVienResult;
import com.badmintonhub.application.admin.result.AdminKhuyenMaiResult;
import com.badmintonhub.application.admin.result.AdminDichVuResult;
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

    @PostMapping("/loaisans")
    public ApiResponse<AdminLoaiSanResult> createLoaiSan(@Valid @RequestBody final LoaiSanRequest request,
                                                     final Principal principal) {
        return ApiResponse.success(useCase.createLoaiSan(actorId(principal), request.code(),
                request.basePricePerHour(), request.locationNote(), request.status()));
    }

    @PutMapping("/loaisans/{loaisanId}")
    public ApiResponse<AdminLoaiSanResult> updateLoaiSan(@PathVariable final UUID loaisanId,
                                                     @Valid @RequestBody final LoaiSanRequest request,
                                                     final Principal principal) {
        return ApiResponse.success(useCase.updateLoaiSan(actorId(principal), loaisanId, request.code(),
                request.basePricePerHour(), request.locationNote(), request.status()));
    }

    @PatchMapping("/loaisans/{loaisanId}/status")
    public ApiResponse<AdminLoaiSanResult> updateTrangThaiVanHanh(@PathVariable final UUID loaisanId,
                                                           @Valid @RequestBody final StatusRequest request,
                                                           final Principal principal) {
        return ApiResponse.success(useCase.updateTrangThaiVanHanh(actorId(principal), loaisanId, request.status()));
    }

    @GetMapping("/loaisans")
    public ApiResponse<List<AdminLoaiSanResult>> listLoaiSans() {
        return ApiResponse.success(useCase.listLoaiSans());
    }

    @PostMapping("/service-items")
    public ApiResponse<AdminDichVuResult> createDichVu(
            @Valid @RequestBody final DichVuRequest request, final Principal principal) {
        return ApiResponse.success(useCase.createDichVu(actorId(principal), request.name(), request.type(),
                request.price(), request.stockQuantity(), request.status()));
    }

    @PutMapping("/service-items/{dichVuId}")
    public ApiResponse<AdminDichVuResult> updateDichVu(@PathVariable final UUID dichVuId,
                                                                 @Valid @RequestBody final DichVuRequest request,
                                                                 final Principal principal) {
        return ApiResponse.success(useCase.updateDichVu(actorId(principal), dichVuId, request.name(),
                request.type(), request.price(), request.stockQuantity(), request.status()));
    }

    @PatchMapping("/service-items/{dichVuId}/stock")
    public ApiResponse<AdminDichVuResult> adjustDichVuStock(@PathVariable final UUID dichVuId,
                                                                      @Valid @RequestBody final StockAdjustmentRequest request,
                                                                      final Principal principal) {
        return ApiResponse.success(useCase.adjustDichVuStock(actorId(principal), dichVuId,
                request.adjustment(), request.reason()));
    }

    @PatchMapping("/service-items/{dichVuId}/status")
    public ApiResponse<AdminDichVuResult> updateTrangThaiDichVu(@PathVariable final UUID dichVuId,
                                                                       @Valid @RequestBody final StatusRequest request,
                                                                       final Principal principal) {
        return ApiResponse.success(useCase.updateTrangThaiDichVu(actorId(principal), dichVuId,
                request.status()));
    }

    @GetMapping("/service-items")
    public ApiResponse<List<AdminDichVuResult>> listDichVus() {
        return ApiResponse.success(useCase.listDichVus());
    }

    @PostMapping("/khuyenmais")
    public ApiResponse<AdminKhuyenMaiResult> createKhuyenMai(@Valid @RequestBody final KhuyenMaiRequest request,
                                                             final Principal principal) {
        return ApiResponse.success(useCase.createKhuyenMai(actorId(principal), request.code(),
                request.loaiGiamGia(), request.discountValue(), request.remainingQuantity(), request.expiredAt(),
                request.status()));
    }

    @PutMapping("/khuyenmais/{khuyenmaiId}")
    public ApiResponse<AdminKhuyenMaiResult> updateKhuyenMai(@PathVariable final UUID khuyenmaiId,
                                                             @Valid @RequestBody final KhuyenMaiRequest request,
                                                             final Principal principal) {
        return ApiResponse.success(useCase.updateKhuyenMai(actorId(principal), khuyenmaiId, request.code(),
                request.loaiGiamGia(), request.discountValue(), request.remainingQuantity(), request.expiredAt(),
                request.status()));
    }

    @PatchMapping("/khuyenmais/{khuyenmaiId}/status")
    public ApiResponse<AdminKhuyenMaiResult> updateTrangThaiKhuyenMai(@PathVariable final UUID khuyenmaiId,
                                                                   @Valid @RequestBody final StatusRequest request,
                                                                   final Principal principal) {
        return ApiResponse.success(useCase.updateTrangThaiKhuyenMai(actorId(principal), khuyenmaiId, request.status()));
    }

    @GetMapping("/khuyenmais")
    public ApiResponse<List<AdminKhuyenMaiResult>> listKhuyenMais() {
        return ApiResponse.success(useCase.listKhuyenMais());
    }

    @PostMapping("/nhanviens")
    public ApiResponse<AdminNhanVienResult> createNhanVien(@Valid @RequestBody final NhanVienRequest request,
                                                           final Principal principal) {
        return ApiResponse.success(useCase.createNhanVien(actorId(principal), request.fullName(), request.username(),
                request.password(), request.role(), request.status()));
    }

    @PatchMapping("/nhanviens/{nhanvienId}/status")
    public ApiResponse<AdminNhanVienResult> updateTrangThaiNhanVien(@PathVariable final UUID nhanvienId,
                                                                 @Valid @RequestBody final StatusRequest request,
                                                                 final Principal principal) {
        return ApiResponse.success(useCase.updateTrangThaiNhanVien(actorId(principal), nhanvienId, request.status()));
    }

    @PatchMapping("/nhanviens/{nhanvienId}/role")
    public ApiResponse<AdminNhanVienResult> updateNhanVienVaiTro(@PathVariable final UUID nhanvienId,
                                                               @Valid @RequestBody final VaiTroRequest request,
                                                               final Principal principal) {
        return ApiResponse.success(useCase.updateNhanVienVaiTro(actorId(principal), nhanvienId, request.role()));
    }

    @GetMapping("/nhanviens")
    public ApiResponse<List<AdminNhanVienResult>> listNhanViens() {
        return ApiResponse.success(useCase.listNhanViens());
    }

    private UUID actorId(final Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Authenticated nhanvien is required");
        }
        return UUID.fromString(principal.getName());
    }
}

record LoaiSanRequest(@NotBlank String code, @NotNull BigDecimal basePricePerHour, String locationNote,
                    @NotBlank String status) {
}

record DichVuRequest(@NotBlank String name, @NotBlank String type, @NotNull BigDecimal price,
                          int stockQuantity, @NotBlank String status) {
}

record KhuyenMaiRequest(@NotBlank String code, @NotBlank String loaiGiamGia, @NotNull BigDecimal discountValue,
                        int remainingQuantity, @NotNull LocalDateTime expiredAt, @NotBlank String status) {
}

record NhanVienRequest(@NotBlank String fullName, @NotBlank String username, @NotBlank String password,
                       @NotBlank String role, @NotBlank String status) {
}

record StatusRequest(@NotBlank String status) {
}

record VaiTroRequest(@NotBlank String role) {
}

record StockAdjustmentRequest(int adjustment, @NotBlank String reason) {
}



package com.badmintonhub.adapter.in.web.khachhang;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.khachhang.port.in.KhachHangManagementUseCase;
import com.badmintonhub.application.khachhang.result.KhachHangResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/khachhangs")
public class KhachHangController {

    private final KhachHangManagementUseCase useCase;

    public KhachHangController(final KhachHangManagementUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping
    public ApiResponse<List<KhachHangResult>> listKhachHangs(@RequestParam(required = false) final String keyword) {
        return ApiResponse.success(useCase.listKhachHangs(keyword));
    }

    @GetMapping("/by-phone/{phoneNumber}")
    public ApiResponse<KhachHangResult> findByPhone(@PathVariable final String phoneNumber) {
        return ApiResponse.success(useCase.findByPhone(phoneNumber).orElse(null));
    }

    @PostMapping
    public ApiResponse<KhachHangResult> createKhachHang(@Valid @RequestBody final KhachHangRequest request) {
        return ApiResponse.success(useCase.createKhachHang(request.fullName(), request.phoneNumber(), request.email(), request.status()));
    }

    @PutMapping("/{khachhangId}")
    public ApiResponse<KhachHangResult> updateKhachHang(@PathVariable final UUID khachhangId, @Valid @RequestBody final KhachHangRequest request) {
        return ApiResponse.success(useCase.updateKhachHang(khachhangId, request.fullName(), request.phoneNumber(), request.email(), request.status()));
    }

    @PatchMapping("/{khachhangId}/status")
    public ApiResponse<KhachHangResult> updateStatus(@PathVariable final UUID khachhangId, @Valid @RequestBody final KhachHangStatusRequest request) {
        return ApiResponse.success(useCase.updateKhachHangStatus(khachhangId, request.status()));
    }

    @PatchMapping("/{khachhangId}/blacklist")
    public ApiResponse<KhachHangResult> blacklist(@PathVariable final UUID khachhangId) {
        return ApiResponse.success(useCase.updateKhachHangStatus(khachhangId, "BLACKLIST"));
    }

    @PatchMapping("/{khachhangId}/activate")
    public ApiResponse<KhachHangResult> activate(@PathVariable final UUID khachhangId) {
        return ApiResponse.success(useCase.updateKhachHangStatus(khachhangId, "ACTIVE"));
    }
}



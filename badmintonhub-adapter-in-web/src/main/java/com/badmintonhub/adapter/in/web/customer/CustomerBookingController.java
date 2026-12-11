package com.badmintonhub.adapter.in.web.customer;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.customer.port.in.CustomerBookingUseCase;
import com.badmintonhub.application.customer.result.CustomerBookingResult;
import com.badmintonhub.application.customer.result.CustomerDepositResult;
import com.badmintonhub.application.customer.result.OccupiedSlotResult;
import com.badmintonhub.application.query.port.in.ListLoaiSansUseCase;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * API dành cho vai trò CUSTOMER. Request body KHÔNG có khachhangId: chủ sở hữu luôn được suy ra từ JWT (chống
 * mass-assignment & IDOR).
 */
@RestController
@RequestMapping("/api/v1/customer")
public class CustomerBookingController {

    /**
     * {@code khachhangId} chỉ tồn tại để demo lỗ hổng mass assignment: bản chính bỏ qua giá trị này, chủ đơn luôn lấy
     * từ JWT.
     */
    public record CreateCustomerBookingRequest(@NotNull UUID loaisanId, @NotNull LocalDateTime startTime,
                                               @NotNull LocalDateTime endTime, UUID khachhangId) {
    }

    public record CancelCustomerBookingRequest(@Size(max = 200) String reason) {
    }

    private final CustomerBookingUseCase customerBookingUseCase;
    private final ListLoaiSansUseCase listLoaiSansUseCase;

    public CustomerBookingController(final CustomerBookingUseCase customerBookingUseCase,
                                     final ListLoaiSansUseCase listLoaiSansUseCase) {
        this.customerBookingUseCase = customerBookingUseCase;
        this.listLoaiSansUseCase = listLoaiSansUseCase;
    }

    @GetMapping("/courts")
    public ApiResponse<?> courts() {
        return ApiResponse.success(listLoaiSansUseCase.listLoaiSans());
    }

    /**
     * Khung giờ đã có người đặt trong ngày (để hiển thị lưới giờ trống), không lộ thông tin người đặt.
     */
    @GetMapping("/availability")
    public ApiResponse<List<OccupiedSlotResult>> availability(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate date,
                                                              final Principal principal) {
        return ApiResponse.success(customerBookingUseCase.availability(accountId(principal), date));
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CustomerBookingResult> create(@Valid @RequestBody final CreateCustomerBookingRequest request,
                                                     final Principal principal) {
        return ApiResponse.success(customerBookingUseCase.create(accountId(principal),
                request.loaisanId(),
                request.startTime(),
                request.endTime(),
                request.khachhangId()));
    }

    @GetMapping("/bookings")
    public ApiResponse<List<CustomerBookingResult>> listMine(final Principal principal) {
        return ApiResponse.success(customerBookingUseCase.listMine(accountId(principal)));
    }

    @GetMapping("/bookings/{lichdatId}")
    public ApiResponse<CustomerBookingResult> getMine(@PathVariable final UUID lichdatId, final Principal principal) {
        return ApiResponse.success(customerBookingUseCase.getMine(accountId(principal), lichdatId));
    }

    @PostMapping("/bookings/{lichdatId}/cancel")
    public ApiResponse<CustomerBookingResult> cancel(@PathVariable final UUID lichdatId,
                                                     @Valid @RequestBody(required = false) final CancelCustomerBookingRequest request,
                                                     final Principal principal) {
        return ApiResponse.success(customerBookingUseCase.cancelMine(accountId(principal),
                lichdatId,
                request == null ? null : request.reason()));
    }

    @PostMapping("/bookings/{lichdatId}/check-in")
    public ApiResponse<CustomerBookingResult> checkIn(@PathVariable final UUID lichdatId, final Principal principal) {
        return ApiResponse.success(customerBookingUseCase.checkInMine(accountId(principal), lichdatId));
    }

    /**
     * Số tiền cọc, mã QR và hạn chót chuyển khoản của đơn đang chờ cọc.
     */
    @GetMapping("/bookings/{lichdatId}/deposit")
    public ApiResponse<CustomerDepositResult> deposit(@PathVariable final UUID lichdatId, final Principal principal) {
        return ApiResponse.success(customerBookingUseCase.depositOf(accountId(principal), lichdatId));
    }

    /**
     * Chỉ bật ở môi trường demo: giả lập ngân hàng báo đã nhận tiền cọc.
     */
    @PostMapping("/bookings/{lichdatId}/deposit/simulate")
    public ApiResponse<CustomerBookingResult> simulateDeposit(@PathVariable final UUID lichdatId,
                                                              final Principal principal) {
        return ApiResponse.success(customerBookingUseCase.simulateDepositPayment(accountId(principal), lichdatId));
    }

    private UUID accountId(final Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Authentication is required");
        }
        return UUID.fromString(principal.getName());
    }
}

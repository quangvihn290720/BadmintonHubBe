package com.badmintonhub.adapter.in.web.customer;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.customer.port.in.CustomerManagementUseCase;
import com.badmintonhub.application.customer.result.CustomerResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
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
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerManagementUseCase useCase;

    public CustomerController(final CustomerManagementUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping
    public ApiResponse<List<CustomerResult>> listCustomers(@RequestParam(required = false) final String keyword) {
        return ApiResponse.success(useCase.listCustomers(keyword));
    }

    @GetMapping("/by-phone/{phoneNumber}")
    public ApiResponse<CustomerResult> findByPhone(@PathVariable final String phoneNumber) {
        return ApiResponse.success(useCase.findByPhone(phoneNumber).orElse(null));
    }

    @PostMapping
    public ApiResponse<CustomerResult> createCustomer(@Valid @RequestBody final CustomerRequest request) {
        return ApiResponse.success(useCase.createCustomer(request.fullName(), request.phoneNumber(), request.email(),
                request.status()));
    }

    @PutMapping("/{customerId}")
    public ApiResponse<CustomerResult> updateCustomer(@PathVariable final UUID customerId,
                                                      @Valid @RequestBody final CustomerRequest request) {
        return ApiResponse.success(useCase.updateCustomer(customerId, request.fullName(), request.phoneNumber(),
                request.email(), request.status()));
    }

    @PatchMapping("/{customerId}/status")
    public ApiResponse<CustomerResult> updateStatus(@PathVariable final UUID customerId,
                                                    @Valid @RequestBody final CustomerStatusRequest request) {
        return ApiResponse.success(useCase.updateCustomerStatus(customerId, request.status()));
    }

    @PatchMapping("/{customerId}/blacklist")
    public ApiResponse<CustomerResult> blacklist(@PathVariable final UUID customerId) {
        return ApiResponse.success(useCase.updateCustomerStatus(customerId, "BLACKLISTED"));
    }

    @PatchMapping("/{customerId}/activate")
    public ApiResponse<CustomerResult> activate(@PathVariable final UUID customerId) {
        return ApiResponse.success(useCase.updateCustomerStatus(customerId, "ACTIVE"));
    }
}

record CustomerRequest(
        @NotBlank String fullName,
        @NotBlank @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0") String phoneNumber,
        String email,
        String status
) {
}

record CustomerStatusRequest(@NotBlank String status) {
}

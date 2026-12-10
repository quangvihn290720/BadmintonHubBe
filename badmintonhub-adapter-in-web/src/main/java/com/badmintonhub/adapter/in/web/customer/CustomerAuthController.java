package com.badmintonhub.adapter.in.web.customer;

import com.badmintonhub.adapter.in.web.shared.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.auth.service.TokenPair;
import com.badmintonhub.application.customer.port.in.CustomerAuthUseCase;
import com.badmintonhub.application.customer.result.CustomerRegistrationResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/auth")
public class CustomerAuthController {

    public record RegisterRequest(@NotBlank @Size(max = 100) String fullName,
                                  @NotBlank @Email @Size(max = 150) String email,
                                  @NotBlank @Size(max = 15) String phoneNumber,
                                  @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record CustomerLoginRequest(@NotBlank @Size(max = 150) String email,
                                       @NotBlank @Size(max = 128) String password) {
    }

    public record EmailRequest(@NotBlank @Size(max = 150) String email) {
    }

    public record TokenRequest(@NotBlank @Size(max = 200) String token) {
    }

    private final CustomerAuthUseCase customerAuthUseCase;

    public CustomerAuthController(final CustomerAuthUseCase customerAuthUseCase) {
        this.customerAuthUseCase = customerAuthUseCase;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CustomerRegistrationResult> register(@Valid @RequestBody final RegisterRequest request) {
        return ApiResponse.success(customerAuthUseCase.register(new CustomerAuthUseCase.RegisterCommand(
                request.fullName(), request.email(), request.phoneNumber(), request.password())));
    }

    /**
     * Link trong email xác thực trỏ tới endpoint này.
     */
    @GetMapping("/verify-email")
    public ApiResponse<String> verifyEmailLink(@RequestParam("token") final String token) {
        customerAuthUseCase.verifyEmail(token);
        return ApiResponse.success("Email verified. You can now sign in.");
    }

    @PostMapping("/verify-email")
    public ApiResponse<String> verifyEmail(@Valid @RequestBody final TokenRequest request) {
        customerAuthUseCase.verifyEmail(request.token());
        return ApiResponse.success("Email verified. You can now sign in.");
    }

    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<String> resendVerification(@Valid @RequestBody final EmailRequest request) {
        customerAuthUseCase.resendVerification(request.email());
        return ApiResponse.success("If the account exists and is not verified, a new email has been sent.");
    }

    @PostMapping("/login")
    public ApiResponse<TokenPair> login(@Valid @RequestBody final CustomerLoginRequest request,
                                        final HttpServletRequest httpRequest) {
        return ApiResponse.success(customerAuthUseCase.login(request.email(), request.password(), ClientIp.of(httpRequest)));
    }
}

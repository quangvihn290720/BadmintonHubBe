package com.badmintonhub.adapter.in.web.auth;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.auth.port.in.RefreshTokenUseCase;
import com.badmintonhub.application.auth.service.TokenPair;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Làm mới (rotation) và thu hồi (logout) refresh token — dùng chung cho nhân viên và khách hàng.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class TokenController {

    public record RefreshRequest(@NotBlank @Size(max = 200) String refreshToken) {
    }

    private final RefreshTokenUseCase refreshTokenUseCase;

    public TokenController(final RefreshTokenUseCase refreshTokenUseCase) {
        this.refreshTokenUseCase = refreshTokenUseCase;
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenPair> refresh(@Valid @RequestBody final RefreshRequest request) {
        return ApiResponse.success(refreshTokenUseCase.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody final RefreshRequest request) {
        refreshTokenUseCase.logout(request.refreshToken());
        return ApiResponse.success(null);
    }
}

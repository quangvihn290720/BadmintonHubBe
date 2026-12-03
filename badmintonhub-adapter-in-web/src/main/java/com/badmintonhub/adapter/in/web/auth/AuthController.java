package com.badmintonhub.adapter.in.web.auth;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.auth.port.in.LoginUseCase;
import com.badmintonhub.application.auth.port.in.LogoutUseCase;
import com.badmintonhub.application.auth.port.in.RefreshAccessTokenUseCase;
import com.badmintonhub.application.auth.service.LoginCommand;
import com.badmintonhub.application.auth.service.LoginResult;
import com.badmintonhub.application.auth.service.LogoutCommand;
import com.badmintonhub.application.auth.service.RefreshAccessTokenCommand;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final LoginUseCase loginUseCase;
    private final RefreshAccessTokenUseCase refreshAccessTokenUseCase;
    private final LogoutUseCase logoutUseCase;

    public AuthController(final LoginUseCase loginUseCase, final RefreshAccessTokenUseCase refreshAccessTokenUseCase, final LogoutUseCase logoutUseCase) {
        this.loginUseCase = loginUseCase;
        this.refreshAccessTokenUseCase = refreshAccessTokenUseCase;
        this.logoutUseCase = logoutUseCase;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody final LoginRequest request, final HttpServletRequest httpRequest) {
        // getRemoteAddr() is the TCP peer, or the client resolved from X-Forwarded-For by the server's
        // forward-headers strategy (trusted proxies only). Never read X-Forwarded-For here: clients can forge it.
        final LoginResult result = loginUseCase.login(new LoginCommand(request.username(), request.password(), httpRequest.getRemoteAddr()));
        return ApiResponse.success(toResponse(result));
    }

    /** Public: called when the access token has expired. Spends the refresh token and returns a new pair. */
    @PostMapping("/refresh")
    public ApiResponse<LoginResponse> refresh(@Valid @RequestBody final RefreshTokenRequest request) {
        return ApiResponse.success(toResponse(refreshAccessTokenUseCase.refresh(new RefreshAccessTokenCommand(request.refreshToken()))));
    }

    /** Needs the access token: blacklists it for the rest of its life and revokes the refresh token's session. */
    @PostMapping("/logout")
    public ApiResponse<Void> logout(@AuthenticationPrincipal final Jwt accessToken, @Valid @RequestBody(required = false) final LogoutRequest request) {
        final String refreshToken = request == null ? null : request.refreshToken();
        logoutUseCase.logout(new LogoutCommand(accessToken.getId(), accessToken.getExpiresAt(), refreshToken));
        return ApiResponse.success(null);
    }

    private static LoginResponse toResponse(final LoginResult result) {
        return new LoginResponse(result.accessToken(), result.tokenType(), result.expiresIn(), result.nhanvienId(), result.username(), result.role(), result.refreshToken(), result.refreshExpiresIn());
    }
}

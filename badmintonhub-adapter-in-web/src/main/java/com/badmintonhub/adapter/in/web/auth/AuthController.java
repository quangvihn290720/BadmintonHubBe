package com.badmintonhub.adapter.in.web.auth;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.auth.port.in.LoginUseCase;
import com.badmintonhub.application.auth.service.LoginCommand;
import com.badmintonhub.application.auth.service.LoginResult;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final LoginUseCase loginUseCase;

    public AuthController(final LoginUseCase loginUseCase) {
        this.loginUseCase = loginUseCase;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody final LoginRequest request, final HttpServletRequest httpRequest) {
        // getRemoteAddr() is the TCP peer, or the client resolved from X-Forwarded-For by the server's
        // forward-headers strategy (trusted proxies only). Never read X-Forwarded-For here: clients can forge it.
        final LoginResult result = loginUseCase.login(new LoginCommand(request.username(), request.password(), httpRequest.getRemoteAddr()));
        return ApiResponse.success(new LoginResponse(result.accessToken(), result.tokenType(), result.expiresIn(), result.nhanvienId(), result.username(), result.role()));
    }
}


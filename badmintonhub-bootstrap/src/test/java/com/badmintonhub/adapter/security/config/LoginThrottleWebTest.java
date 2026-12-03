package com.badmintonhub.adapter.security.config;

import com.badmintonhub.adapter.in.web.auth.AuthController;
import com.badmintonhub.adapter.in.web.shared.GlobalExceptionHandler;
import com.badmintonhub.application.auth.port.in.LoginUseCase;
import com.badmintonhub.application.auth.service.LoginCommand;
import com.badmintonhub.application.auth.service.LoginResult;
import com.badmintonhub.application.auth.service.LoginThrottledException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@ImportAutoConfiguration({SecurityAutoConfiguration.class, ServletWebSecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class, OAuth2ResourceServerAutoConfiguration.class})
@Import({AuthController.class, GlobalExceptionHandler.class, SecurityConfig.class})
class LoginThrottleWebTest {

    private static final String LOGIN_BODY = "{\"username\":\"admin\",\"password\":\"admin123\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LoginUseCase loginUseCase;

    @MockitoBean
    private com.badmintonhub.application.auth.port.in.RefreshAccessTokenUseCase refreshAccessTokenUseCase;

    @MockitoBean
    private com.badmintonhub.application.auth.port.in.LogoutUseCase logoutUseCase;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void loginPassesClientIpToUseCase() throws Exception {
        when(loginUseCase.login(any())).thenReturn(new LoginResult("jwt", "Bearer", 3600, UUID.randomUUID(), "admin", "ADMIN", "refresh-1", 604800));

        mockMvc.perform(post("/api/v1/auth/login").contentType(APPLICATION_JSON).content(LOGIN_BODY)
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.7");
                            return request;
                        }))
                .andExpect(status().isOk());

        final ArgumentCaptor<LoginCommand> command = ArgumentCaptor.forClass(LoginCommand.class);
        verify(loginUseCase).login(command.capture());
        assertEquals("203.0.113.7", command.getValue().clientIp());
        assertEquals("admin", command.getValue().username());
    }

    @Test
    void throttledLoginReturns429WithRetryAfter() throws Exception {
        when(loginUseCase.login(any())).thenThrow(new LoginThrottledException(Duration.ofSeconds(540)));

        mockMvc.perform(post("/api/v1/auth/login").contentType(APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "540"))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void overlongUsernameIsRejectedBeforeReachingUseCase() throws Exception {
        final String body = "{\"username\":\"" + "a".repeat(51) + "\",\"password\":\"x\"}";

        mockMvc.perform(post("/api/v1/auth/login").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }
}

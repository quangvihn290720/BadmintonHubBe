package com.badmintonhub.adapter.security.config;

import com.badmintonhub.adapter.in.web.auth.AuthController;
import com.badmintonhub.adapter.in.web.shared.GlobalExceptionHandler;
import com.badmintonhub.application.auth.port.in.LoginUseCase;
import com.badmintonhub.application.auth.port.in.LogoutUseCase;
import com.badmintonhub.application.auth.port.in.RefreshAccessTokenUseCase;
import com.badmintonhub.application.auth.service.LoginResult;
import com.badmintonhub.application.auth.service.LogoutCommand;
import com.badmintonhub.application.auth.service.RefreshAccessTokenCommand;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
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

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@ImportAutoConfiguration({SecurityAutoConfiguration.class, ServletWebSecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class, OAuth2ResourceServerAutoConfiguration.class})
@Import({AuthController.class, GlobalExceptionHandler.class, SecurityConfig.class})
class TokenSessionWebTest {

    private static final LoginResult TOKENS = new LoginResult("jwt-2", "Bearer", 900, UUID.randomUUID(), "admin", "ADMIN", "refresh-2", 604800);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LoginUseCase loginUseCase;

    @MockitoBean
    private RefreshAccessTokenUseCase refreshAccessTokenUseCase;

    @MockitoBean
    private LogoutUseCase logoutUseCase;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void loginReturnsRefreshToken() throws Exception {
        when(loginUseCase.login(any())).thenReturn(TOKENS);

        mockMvc.perform(post("/api/v1/auth/login").contentType(APPLICATION_JSON).content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.refreshToken").value("refresh-2"))
                .andExpect(jsonPath("$.data.refreshExpiresIn").value(604800));
    }

    @Test
    void refreshNeedsNoAccessTokenAndReturnsNewPair() throws Exception {
        when(refreshAccessTokenUseCase.refresh(any())).thenReturn(TOKENS);

        mockMvc.perform(post("/api/v1/auth/refresh").contentType(APPLICATION_JSON).content("{\"refreshToken\":\"refresh-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").value("jwt-2"))
                .andExpect(jsonPath("$.data.refreshToken").value("refresh-2"));

        verify(refreshAccessTokenUseCase).refresh(new RefreshAccessTokenCommand("refresh-1"));
    }

    @Test
    void refreshWithoutTokenIsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refreshWithInvalidTokenIsUnauthorized() throws Exception {
        when(refreshAccessTokenUseCase.refresh(any())).thenThrow(new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid refresh token"));

        mockMvc.perform(post("/api/v1/auth/refresh").contentType(APPLICATION_JSON).content("{\"refreshToken\":\"stolen\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRequiresAccessToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout").contentType(APPLICATION_JSON).content("{\"refreshToken\":\"refresh-1\"}"))
                .andExpect(status().isUnauthorized());

        verify(logoutUseCase, never()).logout(any());
    }

    @Test
    void logoutPassesAccessTokenIdExpiryAndRefreshToken() throws Exception {
        final Instant expiresAt = Instant.parse("2026-12-03T10:15:00Z");

        mockMvc.perform(post("/api/v1/auth/logout").contentType(APPLICATION_JSON).content("{\"refreshToken\":\"refresh-1\"}")
                        .with(jwt().jwt(token -> token.jti("jti-1").issuedAt(expiresAt.minusSeconds(900)).expiresAt(expiresAt))))
                .andExpect(status().isOk());

        verify(logoutUseCase).logout(new LogoutCommand("jti-1", expiresAt, "refresh-1"));
    }

    @Test
    void logoutWithoutBodyStillRevokesAccessToken() throws Exception {
        final Instant expiresAt = Instant.parse("2026-12-03T10:15:00Z");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .with(jwt().jwt(token -> token.jti("jti-1").issuedAt(expiresAt.minusSeconds(900)).expiresAt(expiresAt))))
                .andExpect(status().isOk());

        final ArgumentCaptor<LogoutCommand> command = ArgumentCaptor.forClass(LogoutCommand.class);
        verify(logoutUseCase).logout(command.capture());
        assertEquals("jti-1", command.getValue().accessTokenId());
        assertNull(command.getValue().refreshToken());
    }
}

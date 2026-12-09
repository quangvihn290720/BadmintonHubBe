package com.badmintonhub.application.auth.service;

import java.util.UUID;

public record LoginResult(String accessToken, String tokenType, long expiresIn, UUID nhanvienId, String username,
                          String role, String refreshToken, long refreshExpiresIn) {

    public LoginResult(final String accessToken, final String tokenType, final long expiresIn, final UUID nhanvienId,
                       final String username, final String role) {
        this(accessToken, tokenType, expiresIn, nhanvienId, username, role, null, 0);
    }
}

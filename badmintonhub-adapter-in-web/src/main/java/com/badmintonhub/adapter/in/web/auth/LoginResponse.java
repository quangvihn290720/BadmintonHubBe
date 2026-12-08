package com.badmintonhub.adapter.in.web.auth;

import java.util.UUID;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, UUID nhanvienId, String username,
                            String role, String refreshToken, long refreshExpiresIn) {

    public LoginResponse(final String accessToken, final String tokenType, final long expiresIn, final UUID nhanvienId,
                         final String username, final String role) {
        this(accessToken, tokenType, expiresIn, nhanvienId, username, role, null, 0);
    }
}


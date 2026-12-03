package com.badmintonhub.adapter.in.web.auth;

import java.util.UUID;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, UUID nhanvienId, String username,
                            String role, String refreshToken, long refreshExpiresIn) {
}

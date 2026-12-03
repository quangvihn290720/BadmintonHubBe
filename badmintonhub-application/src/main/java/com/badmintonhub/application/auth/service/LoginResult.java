package com.badmintonhub.application.auth.service;

import java.util.UUID;

public record LoginResult(String accessToken, String tokenType, long expiresIn, UUID nhanvienId, String username,
                          String role, String refreshToken, long refreshExpiresIn) {
}

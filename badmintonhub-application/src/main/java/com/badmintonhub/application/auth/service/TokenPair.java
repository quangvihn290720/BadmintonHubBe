package com.badmintonhub.application.auth.service;

import java.util.UUID;

public record TokenPair(String accessToken, String tokenType, long expiresIn, String refreshToken,
                        long refreshExpiresIn,
                        UUID subjectId, String username, String role) {
}

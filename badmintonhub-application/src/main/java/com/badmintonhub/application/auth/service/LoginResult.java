package com.badmintonhub.application.auth.service;

import java.util.UUID;

public record LoginResult(String accessToken, String tokenType, long expiresIn, UUID employeeId, String username,
                          String role) {
}

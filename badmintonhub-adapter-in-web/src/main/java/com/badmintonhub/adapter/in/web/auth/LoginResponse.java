package com.badmintonhub.adapter.in.web.auth;

import java.util.UUID;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, UUID employeeId, String username,
                            String role) {
}

package com.badmintonhub.adapter.in.web.auth;

import jakarta.validation.constraints.Size;

/** Body of POST /api/v1/auth/logout; the refresh token is optional but should be sent to end the session fully. */
public record LogoutRequest(@Size(max = 128) String refreshToken) {
}

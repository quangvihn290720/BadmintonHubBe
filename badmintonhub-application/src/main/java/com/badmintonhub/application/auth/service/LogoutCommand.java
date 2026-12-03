package com.badmintonhub.application.auth.service;

import java.time.Instant;

/**
 * @param accessTokenId        JWT id ({@code jti}) of the access token used to call logout; may be null for old tokens
 * @param accessTokenExpiresAt expiry of that access token
 * @param refreshToken         refresh token to revoke; optional
 */
public record LogoutCommand(String accessTokenId, Instant accessTokenExpiresAt, String refreshToken) {
}

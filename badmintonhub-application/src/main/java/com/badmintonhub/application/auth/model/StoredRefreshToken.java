package com.badmintonhub.application.auth.model;

import java.util.UUID;

/**
 * A refresh token as the server keeps it: only its SHA-256 hash, never the raw value.
 * Every token issued by one login and its rotations share a {@code familyId}.
 */
public record StoredRefreshToken(String tokenHash, UUID nhanvienId, String familyId) {
}

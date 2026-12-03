package com.badmintonhub.application.auth.service;

import java.time.Duration;

public record IssuedRefreshToken(String value, Duration expiresIn) {
}

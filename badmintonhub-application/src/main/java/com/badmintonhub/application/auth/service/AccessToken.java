package com.badmintonhub.application.auth.service;

import java.time.Duration;

public record AccessToken(String value, Duration expiresIn) {
}

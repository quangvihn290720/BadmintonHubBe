package com.badmintonhub.application.auth.service;

import java.util.UUID;

public record RotatedRefreshToken(UUID nhanvienId, IssuedRefreshToken next) {
}

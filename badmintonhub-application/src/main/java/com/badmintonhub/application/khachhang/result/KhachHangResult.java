package com.badmintonhub.application.khachhang.result;

import java.time.LocalDateTime;
import java.util.UUID;

public record KhachHangResult(UUID id, String fullName, String phoneNumber, String email, String status,
                              String blacklistReason, long totalLichDats, LocalDateTime createdAt) {
}


package com.badmintonhub.application.customer.result;

import java.time.LocalDateTime;
import java.util.UUID;

public record CustomerResult(UUID id, String fullName, String phoneNumber, String email, String status,
                             long totalBookings, LocalDateTime createdAt) {
}

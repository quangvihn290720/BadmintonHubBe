package com.badmintonhub.application.customer.result;

import java.util.UUID;

public record CustomerRegistrationResult(UUID accountId, String email, boolean emailVerified) {
}

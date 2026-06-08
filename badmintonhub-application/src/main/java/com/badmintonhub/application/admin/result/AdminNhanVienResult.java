package com.badmintonhub.application.admin.result;

import java.util.UUID;

public record AdminNhanVienResult(UUID id, String fullName, String username, String role, String status) {
}


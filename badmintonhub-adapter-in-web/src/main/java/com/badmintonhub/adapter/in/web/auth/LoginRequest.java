package com.badmintonhub.adapter.in.web.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Bounded so an attacker cannot stuff huge strings into throttle keys or BCrypt (which ignores bytes past 72 anyway).
public record LoginRequest(@NotBlank @Size(max = 50) String username, @NotBlank @Size(max = 128) String password) {
}

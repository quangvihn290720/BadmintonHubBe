package com.badmintonhub.adapter.in.web.admin;

import jakarta.validation.constraints.NotBlank;

record NhanVienRequest(@NotBlank String fullName, @NotBlank String username, @NotBlank String password,
                       @NotBlank String role, @NotBlank String status) {
}

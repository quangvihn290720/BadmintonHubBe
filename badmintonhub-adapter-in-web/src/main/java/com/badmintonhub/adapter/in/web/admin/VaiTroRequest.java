package com.badmintonhub.adapter.in.web.admin;

import jakarta.validation.constraints.NotBlank;

record VaiTroRequest(@NotBlank String role) {
}

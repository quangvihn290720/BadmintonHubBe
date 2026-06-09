package com.badmintonhub.adapter.in.web.khunggio;

import jakarta.validation.constraints.NotBlank;

record KhungGioStatusRequest(@NotBlank String status) {
}

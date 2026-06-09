package com.badmintonhub.adapter.in.web.khachhang;

import jakarta.validation.constraints.NotBlank;

record KhachHangStatusRequest(@NotBlank String status) {
}

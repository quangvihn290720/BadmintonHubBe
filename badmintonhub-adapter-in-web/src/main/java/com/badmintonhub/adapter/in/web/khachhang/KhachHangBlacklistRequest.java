package com.badmintonhub.adapter.in.web.khachhang;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record KhachHangBlacklistRequest(
        @NotBlank @Size(max = 500) String reason
) {
}

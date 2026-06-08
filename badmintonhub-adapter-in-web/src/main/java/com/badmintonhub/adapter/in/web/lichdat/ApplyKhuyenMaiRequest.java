package com.badmintonhub.adapter.in.web.lichdat;

import jakarta.validation.constraints.NotBlank;

public record ApplyKhuyenMaiRequest(@NotBlank String khuyenmaiCode) {
}


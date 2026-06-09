package com.badmintonhub.adapter.in.web.khachhang;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

record KhachHangRequest(@NotBlank String fullName,
                        @NotBlank @Pattern(regexp = "^0\\d{9}$", message = "Sá»‘ Ä‘iá»‡n thoáº¡i pháº£i gá»“m 10 chá»¯ sá»‘ vÃ  báº¯t Ä‘áº§u báº±ng sá»‘ 0") String phoneNumber,
                        String email, String status) {
}

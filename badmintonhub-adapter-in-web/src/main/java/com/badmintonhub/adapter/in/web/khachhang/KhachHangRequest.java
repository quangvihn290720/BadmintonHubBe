package com.badmintonhub.adapter.in.web.khachhang;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

record KhachHangRequest(@NotBlank String fullName,
                        @NotBlank @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0") String phoneNumber,
                        String email, String status) {
}

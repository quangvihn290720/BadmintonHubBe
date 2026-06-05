package com.badmintonhub.adapter.in.web.shared;

import java.time.Instant;

public record ApiResponse<T>(boolean success, String code, String message, T data, Instant timestamp) {

    public static <T> ApiResponse<T> success(final T data) {
        return new ApiResponse<>(true, "SUCCESS", "Success", data, Instant.now());
    }

    public static <T> ApiResponse<T> failure(final String code, final String message) {
        return new ApiResponse<>(false, code, message, null, Instant.now());
    }
}

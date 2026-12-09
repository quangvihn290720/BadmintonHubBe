package com.badmintonhub.domain.taikhoan;

import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.nio.charset.StandardCharsets;

/**
 * Chính sách mật khẩu: 8–72 byte (giới hạn của BCrypt), có chữ cái và chữ số.
 */
public final class PasswordPolicy {

    private PasswordPolicy() {
    }

    public static void validate(final String rawPassword) {
        if (rawPassword == null || rawPassword.length() < 8) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Password must be at least 8 characters");
        }
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Password must not exceed 72 bytes");
        }
        final boolean hasLetter = rawPassword.chars().anyMatch(Character::isLetter);
        final boolean hasDigit = rawPassword.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Password must contain letters and digits");
        }
    }
}

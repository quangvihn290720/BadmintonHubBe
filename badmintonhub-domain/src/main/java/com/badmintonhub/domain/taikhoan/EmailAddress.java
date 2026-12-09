package com.badmintonhub.domain.taikhoan;

import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Value Object: email đã chuẩn hóa (trim + lowercase) và hợp lệ về cú pháp.
 */
public record EmailAddress(String value) {

    private static final Pattern PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9.-]{1,180}[.][A-Za-z]{2,24}$");

    public EmailAddress {
        if (value == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Email is required");
        }
        value = value.trim().toLowerCase(Locale.ROOT);
        if (value.length() > 150 || !PATTERN.matcher(value).matches()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Email is invalid");
        }
    }

    /**
     * Dạng che bớt để ghi log/hiển thị, ví dụ: ng***@gmail.com.
     */
    public String masked() {
        final int at = value.indexOf('@');
        final String local = value.substring(0, at);
        final String visible = local.length() <= 2 ? local.substring(0, 1) : local.substring(0, 2);
        return visible + "***" + value.substring(at);
    }
}

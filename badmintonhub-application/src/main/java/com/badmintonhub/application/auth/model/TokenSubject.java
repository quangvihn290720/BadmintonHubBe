package com.badmintonhub.application.auth.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Chủ thể của token: nhân viên (STAFF) hoặc khách hàng (CUSTOMER).
 */
public record TokenSubject(SubjectType type, UUID id, String username, String role) {

    public enum SubjectType {
        STAFF,
        CUSTOMER
    }

    public static final String CUSTOMER_ROLE = "CUSTOMER";

    public TokenSubject {
        Objects.requireNonNull(type);
        Objects.requireNonNull(id);
        Objects.requireNonNull(username);
        Objects.requireNonNull(role);
    }

    public static TokenSubject staff(final NhanVienCredential nhanvien) {
        return new TokenSubject(SubjectType.STAFF, nhanvien.id(), nhanvien.username(), nhanvien.role().name());
    }

    public static TokenSubject customer(final UUID accountId, final String email) {
        return new TokenSubject(SubjectType.CUSTOMER, accountId, email, CUSTOMER_ROLE);
    }
}

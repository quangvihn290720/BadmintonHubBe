package com.badmintonhub.domain.taikhoan;

import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Tài khoản tự phục vụ của khách hàng (User trong Domain Model). Đóng gói các bất biến: mật khẩu chỉ lưu dạng hash,
 * phải xác thực email trước khi đăng nhập, tài khoản bị khóa không đăng nhập được.
 */
public class CustomerAccount {

    private final UUID id;
    private final KhachHangId khachhangId;
    private final EmailAddress email;
    private final String fullName;
    private final String passwordHash;
    private boolean emailVerified;
    private Instant emailVerifiedAt;
    private TrangThaiTaiKhoan status;

    private CustomerAccount(final UUID id,
                            final KhachHangId khachhangId,
                            final EmailAddress email,
                            final String fullName,
                            final String passwordHash,
                            final boolean emailVerified,
                            final Instant emailVerifiedAt,
                            final TrangThaiTaiKhoan status) {
        this.id = Objects.requireNonNull(id);
        this.khachhangId = Objects.requireNonNull(khachhangId);
        this.email = Objects.requireNonNull(email);
        this.fullName = Objects.requireNonNull(fullName);
        this.passwordHash = Objects.requireNonNull(passwordHash);
        this.emailVerified = emailVerified;
        this.emailVerifiedAt = emailVerifiedAt;
        this.status = Objects.requireNonNull(status);
    }

    public static CustomerAccount register(final KhachHangId khachhangId,
                                           final EmailAddress email,
                                           final String fullName,
                                           final String passwordHash) {
        return new CustomerAccount(UUID.randomUUID(),
                khachhangId,
                email,
                fullName,
                passwordHash,
                false,
                null,
                TrangThaiTaiKhoan.ACTIVE);
    }

    public static CustomerAccount restore(final UUID id,
                                          final KhachHangId khachhangId,
                                          final EmailAddress email,
                                          final String fullName,
                                          final String passwordHash,
                                          final boolean emailVerified,
                                          final Instant emailVerifiedAt,
                                          final TrangThaiTaiKhoan status) {
        return new CustomerAccount(id,
                khachhangId,
                email,
                fullName,
                passwordHash,
                emailVerified,
                emailVerifiedAt,
                status);
    }

    public void verifyEmail(final Instant now) {
        if (!emailVerified) {
            this.emailVerified = true;
            this.emailVerifiedAt = Objects.requireNonNull(now);
        }
    }

    public void ensureCanLogin() {
        if (status != TrangThaiTaiKhoan.ACTIVE) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Account is locked");
        }
        if (!emailVerified) {
            throw new BusinessException(ErrorCode.EMAIL_NOT_VERIFIED, "Email has not been verified");
        }
    }

    public boolean isUsable() {
        return status == TrangThaiTaiKhoan.ACTIVE && emailVerified;
    }

    public UUID getId() {
        return id;
    }

    public KhachHangId getKhachHangId() {
        return khachhangId;
    }

    public EmailAddress getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public Instant getEmailVerifiedAt() {
        return emailVerifiedAt;
    }

    public TrangThaiTaiKhoan getStatus() {
        return status;
    }
}

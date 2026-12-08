-- Tài khoản khách hàng tự phục vụ (đăng ký + xác thực email), refresh token (rotation/revocation),
-- nhật ký gửi email (Resend) và tài khoản hệ thống cho kênh đặt sân online.

CREATE TABLE customer_accounts
(
    id                UUID PRIMARY KEY,
    khachhang_id      UUID         NOT NULL UNIQUE REFERENCES khachhangs (id) ON DELETE CASCADE,
    email             VARCHAR(150) NOT NULL,
    full_name         VARCHAR(100) NOT NULL,
    password_hash     VARCHAR(100) NOT NULL,
    email_verified    BOOLEAN      NOT NULL DEFAULT FALSE,
    email_verified_at TIMESTAMPTZ,
    status            VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_customer_accounts_status CHECK (status IN ('ACTIVE', 'LOCKED'))
);

CREATE UNIQUE INDEX ux_customer_accounts_email ON customer_accounts (lower(email));

CREATE TABLE email_verification_tokens
(
    id         UUID PRIMARY KEY,
    account_id UUID        NOT NULL REFERENCES customer_accounts (id) ON DELETE CASCADE,
    token_hash CHAR(64)    NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_email_verification_tokens_account ON email_verification_tokens (account_id);

CREATE TABLE refresh_tokens
(
    id           UUID PRIMARY KEY,
    token_hash   CHAR(64)    NOT NULL UNIQUE,
    family_id    UUID        NOT NULL,
    subject_type VARCHAR(20) NOT NULL,
    subject_id   UUID        NOT NULL,
    expires_at   TIMESTAMPTZ NOT NULL,
    revoked_at   TIMESTAMPTZ,
    replaced_by  UUID,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_refresh_tokens_subject_type CHECK (subject_type IN ('STAFF', 'CUSTOMER'))
);

CREATE INDEX idx_refresh_tokens_family ON refresh_tokens (family_id);
CREATE INDEX idx_refresh_tokens_subject ON refresh_tokens (subject_type, subject_id);

CREATE TABLE email_notification_logs
(
    id                  UUID PRIMARY KEY,
    event_type          VARCHAR(50)  NOT NULL,
    recipient_masked    VARCHAR(160) NOT NULL,
    recipient_hash      CHAR(64)     NOT NULL,
    subject             VARCHAR(200) NOT NULL,
    status              VARCHAR(20)  NOT NULL,
    provider            VARCHAR(20)  NOT NULL,
    provider_message_id VARCHAR(100),
    error_message       VARCHAR(300),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_email_notification_logs_status CHECK (status IN ('SENT', 'FAILED', 'SKIPPED'))
);

CREATE INDEX idx_email_notification_logs_created ON email_notification_logs (created_at DESC);

-- Tài khoản hệ thống đại diện cho kênh đặt sân online (lichdats.nhanvien_id NOT NULL).
-- INACTIVE + hash không hợp lệ => không bao giờ đăng nhập được.
INSERT INTO nhanviens (id, full_name, username, password_hash, role, status, created_at, updated_at)
VALUES ('00000000-0000-0000-0000-0000000000a1'::uuid, 'Online Booking Portal', 'online-portal',
        '!disabled-account-no-login', 'THU_NGAN', 'INACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (username) DO NOTHING;

CREATE INDEX IF NOT EXISTS idx_lichdats_khachhang ON lichdats (khachhang_id);

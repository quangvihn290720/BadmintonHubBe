-- Default demo staff for fresh deployments (legacy nhan_vien had no rows after V3).
-- Password for all accounts: admin123
INSERT INTO nhanviens (id, full_name, username, password_hash, role, status, created_at, updated_at)
VALUES ('11111111-1111-1111-1111-111111111111'::uuid,
        'System Admin',
        'admin',
        '$2a$10$dDbEUaWK0E4E7xeTNuOKueql9Kuj4WpdV1smbE3r78w/ioDqjGKEG',
        'ADMIN',
        'ACTIVE',
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP),
       ('11111111-1111-1111-1111-111111111112'::uuid,
        'Demo Manager',
        'manager',
        '$2a$10$dDbEUaWK0E4E7xeTNuOKueql9Kuj4WpdV1smbE3r78w/ioDqjGKEG',
        'QUAN_LY',
        'ACTIVE',
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP),
       ('11111111-1111-1111-1111-111111111113'::uuid,
        'Demo Cashier',
        'cashier',
        '$2a$10$dDbEUaWK0E4E7xeTNuOKueql9Kuj4WpdV1smbE3r78w/ioDqjGKEG',
        'THU_NGAN',
        'ACTIVE',
        CURRENT_TIMESTAMP,
        CURRENT_TIMESTAMP)
ON CONFLICT (username) DO UPDATE
    SET password_hash = EXCLUDED.password_hash,
        role          = EXCLUDED.role,
        status        = EXCLUDED.status,
        full_name     = EXCLUDED.full_name,
        updated_at    = CURRENT_TIMESTAMP;

CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE lich_dat
(
    id                  VARCHAR(36) PRIMARY KEY,
    ma_booking          VARCHAR(20) UNIQUE NOT NULL,
    khach_hang_id       VARCHAR(36),
    nhan_vien_id        VARCHAR(36) NOT NULL,
    loai_san_id         VARCHAR(36) NOT NULL,
    khung_gio_id        VARCHAR(36) NOT NULL,
    khuyen_mai_id       VARCHAR(36),
    ngay_dat            DATE NOT NULL,
    gio_bat_dau_dk      TIME NOT NULL,
    gio_ket_thuc_dk     TIME NOT NULL,
    gio_ket_thuc_tt     TIME,
    tien_da_coc         DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    tong_tien_san       DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    phu_thu_lo_gio      DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    tong_tien_dv        DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    trang_thai          VARCHAR(20) NOT NULL DEFAULT 'DA_COC',
    CONSTRAINT fk_lich_dat_khach_hang
        FOREIGN KEY (khach_hang_id) REFERENCES khach_hang (id) ON DELETE SET NULL,
    CONSTRAINT fk_lich_dat_nhan_vien
        FOREIGN KEY (nhan_vien_id) REFERENCES nhan_vien (id) ON DELETE RESTRICT,
    CONSTRAINT fk_lich_dat_loai_san
        FOREIGN KEY (loai_san_id) REFERENCES loai_san (id) ON DELETE RESTRICT,
    CONSTRAINT fk_lich_dat_khung_gio
        FOREIGN KEY (khung_gio_id) REFERENCES khung_gio (id) ON DELETE RESTRICT,
    CONSTRAINT fk_lich_dat_khuyen_mai
        FOREIGN KEY (khuyen_mai_id) REFERENCES khuyen_mai (id) ON DELETE SET NULL,
    CONSTRAINT chk_lich_dat_time_range
        CHECK (gio_ket_thuc_dk > gio_bat_dau_dk),
    CONSTRAINT chk_lich_dat_amounts
        CHECK (
            tien_da_coc >= 0
            AND tong_tien_san >= 0
            AND phu_thu_lo_gio >= 0
            AND tong_tien_dv >= 0
        ),
    CONSTRAINT chk_lich_dat_trang_thai
        CHECK (trang_thai IN ('DA_COC', 'DANG_CHOI', 'HOAN_THANH', 'DA_HUY'))
);

CREATE TABLE chi_tiet_dich_vu
(
    id              VARCHAR(36) PRIMARY KEY,
    lich_dat_id     VARCHAR(36) NOT NULL,
    dich_vu_id      VARCHAR(36) NOT NULL,
    so_luong        INT NOT NULL,
    don_gia         DECIMAL(12, 2) NOT NULL,
    ghi_chu         VARCHAR(255),
    CONSTRAINT fk_chi_tiet_dich_vu_lich_dat
        FOREIGN KEY (lich_dat_id) REFERENCES lich_dat (id) ON DELETE CASCADE,
    CONSTRAINT fk_chi_tiet_dich_vu_dich_vu
        FOREIGN KEY (dich_vu_id) REFERENCES dich_vu (id) ON DELETE RESTRICT,
    CONSTRAINT chk_chi_tiet_dich_vu_so_luong
        CHECK (so_luong > 0),
    CONSTRAINT chk_chi_tiet_dich_vu_don_gia
        CHECK (don_gia >= 0)
);

CREATE TABLE thanh_toan
(
    id                  VARCHAR(36) PRIMARY KEY,
    lich_dat_id         VARCHAR(36) NOT NULL,
    nhan_vien_id        VARCHAR(36) NOT NULL,
    loai_giao_dich      VARCHAR(30) NOT NULL,
    phuong_thuc         VARCHAR(20) NOT NULL,
    so_tien             DECIMAL(12, 2) NOT NULL,
    ma_giao_dich        VARCHAR(100),
    thoi_gian           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    trang_thai          VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    CONSTRAINT fk_thanh_toan_lich_dat
        FOREIGN KEY (lich_dat_id) REFERENCES lich_dat (id) ON DELETE CASCADE,
    CONSTRAINT fk_thanh_toan_nhan_vien
        FOREIGN KEY (nhan_vien_id) REFERENCES nhan_vien (id) ON DELETE RESTRICT,
    CONSTRAINT chk_thanh_toan_loai_giao_dich
        CHECK (loai_giao_dich IN ('DAT_COC', 'THANH_TOAN_CUOI_BUOI', 'HOAN_TIEN')),
    CONSTRAINT chk_thanh_toan_phuong_thuc
        CHECK (phuong_thuc IN ('TIEN_MAT', 'CHUYEN_KHOAN', 'MOMO')),
    CONSTRAINT chk_thanh_toan_so_tien
        CHECK (so_tien >= 0),
    CONSTRAINT chk_thanh_toan_trang_thai
        CHECK (trang_thai IN ('PENDING', 'SUCCESS', 'FAILED'))
);

CREATE TABLE idempotency_keys
(
    id              UUID PRIMARY KEY,
    request_key     VARCHAR(100) UNIQUE NOT NULL,
    request_hash    VARCHAR(255) NOT NULL,
    response_body   TEXT,
    status_code     INT,
    status          VARCHAR(30) NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expired_at      TIMESTAMP NOT NULL,
    CONSTRAINT chk_idempotency_keys_status
        CHECK (status IN ('PROCESSING', 'COMPLETED', 'FAILED'))
);

CREATE TABLE outbox_events
(
    id              UUID PRIMARY KEY,
    aggregate_type  VARCHAR(100) NOT NULL,
    aggregate_id    UUID NOT NULL,
    event_type      VARCHAR(100) NOT NULL,
    payload         JSONB NOT NULL,
    status          VARCHAR(30) NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at    TIMESTAMP,
    CONSTRAINT chk_outbox_events_status
        CHECK (status IN ('PENDING', 'PUBLISHED', 'FAILED'))
);

CREATE TABLE audit_logs
(
    id              UUID PRIMARY KEY,
    actor_id        UUID,
    action          VARCHAR(100) NOT NULL,
    entity_type     VARCHAR(100) NOT NULL,
    entity_id       UUID,
    old_value       JSONB,
    new_value       JSONB,
    ip_address      VARCHAR(100),
    user_agent      VARCHAR(255),
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_lich_dat_khach_hang
    ON lich_dat (khach_hang_id);

CREATE INDEX idx_lich_dat_nhan_vien
    ON lich_dat (nhan_vien_id);

CREATE INDEX idx_lich_dat_loai_san_ngay
    ON lich_dat (loai_san_id, ngay_dat);

CREATE INDEX idx_lich_dat_trang_thai
    ON lich_dat (trang_thai);

CREATE INDEX idx_thanh_toan_lich_dat
    ON thanh_toan (lich_dat_id);

CREATE INDEX idx_chi_tiet_dich_vu_lich_dat
    ON chi_tiet_dich_vu (lich_dat_id);

CREATE INDEX idx_audit_logs_entity
    ON audit_logs (entity_type, entity_id);

CREATE INDEX idx_outbox_events_status
    ON outbox_events (status, created_at);

CREATE INDEX idx_idempotency_keys_request_key
    ON idempotency_keys (request_key);

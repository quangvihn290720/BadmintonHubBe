CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE khach_hang RENAME TO khach_hang_legacy;
ALTER TABLE nhan_vien RENAME TO nhan_vien_legacy;
ALTER TABLE loai_san RENAME TO loai_san_legacy;
ALTER TABLE khung_gio RENAME TO khung_gio_legacy;
ALTER TABLE khuyen_mai RENAME TO khuyen_mai_legacy;
ALTER TABLE dich_vu RENAME TO dich_vu_legacy;
ALTER TABLE lich_dat RENAME TO lich_dat_legacy;
ALTER TABLE chi_tiet_dich_vu RENAME TO chi_tiet_dich_vu_legacy;
ALTER TABLE thanh_toan RENAME TO thanh_toan_legacy;

CREATE TABLE khachhangs
(
    id              UUID PRIMARY KEY,
    full_name       VARCHAR(100) NOT NULL,
    phone_number    VARCHAR(15) UNIQUE NOT NULL,
    email           VARCHAR(150),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (status IN ('ACTIVE', 'BLACKLIST'))
);

INSERT INTO khachhangs (id, full_name, phone_number, email, status, created_at, updated_at)
SELECT id::uuid,
       ten,
       so_dien_thoai,
       NULLIF(email, ''),
       trang_thai,
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM khach_hang_legacy;

CREATE TABLE nhanviens
(
    id              UUID PRIMARY KEY,
    full_name       VARCHAR(100) NOT NULL,
    username        VARCHAR(50) UNIQUE NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    role            VARCHAR(20) NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (role IN ('ADMIN', 'THU_NGAN', 'QUAN_LY')),
    CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

INSERT INTO nhanviens (id, full_name, username, password_hash, role, status, created_at, updated_at)
SELECT id::uuid,
       ten,
       username,
       mat_khau,
       vai_tro,
       CASE WHEN trang_thai = 1 THEN 'ACTIVE' ELSE 'INACTIVE' END,
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM nhan_vien_legacy;

CREATE TABLE loaisans
(
    id                  UUID PRIMARY KEY,
    code                VARCHAR(20) UNIQUE NOT NULL,
    base_price_per_hour DECIMAL(12, 2) NOT NULL,
    location_note       VARCHAR(100),
    status              VARCHAR(20) NOT NULL DEFAULT 'SAN_SONG',
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (base_price_per_hour > 0),
    CHECK (status IN ('SAN_SONG', 'BAO_TRI_LUOI'))
);

INSERT INTO loaisans (id, code, base_price_per_hour, location_note, status, created_at, updated_at)
SELECT id::uuid,
       ky_hieu_so_san,
       gia_co_ban_theo_gio,
       NULLIF(vi_tri_text, ''),
       trang_thai_van_hanh,
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM loai_san_legacy;

CREATE TABLE khung_gio
(
    id              UUID PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    start_time      TIME NOT NULL,
    end_time        TIME NOT NULL,
    multiplier      DECIMAL(4, 2) NOT NULL DEFAULT 1.00,
    effective_from  DATE NOT NULL DEFAULT CURRENT_DATE,
    effective_to    DATE,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (end_time > start_time),
    CHECK (multiplier >= 0),
    CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

INSERT INTO khung_gio (id, name, start_time, end_time, multiplier, effective_from, effective_to, status, created_at, updated_at)
SELECT id::uuid,
       CONCAT('Legacy ', TO_CHAR(gio_bat_dau, 'HH24:MI'), '-', TO_CHAR(gio_ket_thuc, 'HH24:MI')),
       gio_bat_dau,
       gio_ket_thuc,
       he_so_gia,
       CURRENT_DATE,
       NULL,
       'ACTIVE',
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM khung_gio_legacy;

CREATE TABLE khuyenmais
(
    id                  UUID PRIMARY KEY,
    code                VARCHAR(20) UNIQUE NOT NULL,
    discount_type       VARCHAR(20) NOT NULL,
    discount_value      DECIMAL(12, 2) NOT NULL,
    remaining_quantity  INT NOT NULL,
    expired_at          TIMESTAMP NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (discount_type IN ('PERCENT', 'FIXED_AMOUNT')),
    CHECK (discount_value >= 0),
    CHECK (remaining_quantity >= 0),
    CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

INSERT INTO khuyenmais (id, code, discount_type, discount_value, remaining_quantity, expired_at, status, created_at, updated_at)
SELECT id::uuid,
       ma_code,
       loai_giam_gia,
       gia_tri_giam,
       so_luong_con_lai,
       han_su_dung,
       'ACTIVE',
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM khuyen_mai_legacy;

CREATE TABLE dich_vu
(
    id              UUID PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    type            VARCHAR(20) NOT NULL,
    price           DECIMAL(12, 2) NOT NULL,
    stock_quantity  INT NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (type IN ('NUOC', 'THUE_VOT', 'DAN_LUOI', 'BAN_CAU')),
    CHECK (price >= 0),
    CHECK (stock_quantity >= 0),
    CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

INSERT INTO dich_vu (id, name, type, price, stock_quantity, status, created_at, updated_at)
SELECT id::uuid,
       ten_dich_vu,
       loai_dich_vu,
       gia_ban,
       ton_kho,
       'ACTIVE',
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM dich_vu_legacy;

CREATE TABLE lichdats
(
    id                  UUID PRIMARY KEY,
    lichdat_code        VARCHAR(20) UNIQUE NOT NULL,
    khachhang_id        UUID,
    nhanvien_id         UUID NOT NULL REFERENCES nhanviens (id) ON DELETE RESTRICT,
    loaisan_id          UUID NOT NULL REFERENCES loaisans (id) ON DELETE RESTRICT,
    khuyenmai_id        UUID REFERENCES khuyenmais (id) ON DELETE SET NULL,
    start_time          TIMESTAMP NOT NULL,
    end_time            TIMESTAMP NOT NULL,
    actual_end_time     TIMESTAMP,
    deposit_amount      DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    loaisan_amount      DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    overtime_amount     DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    service_amount      DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    discount_amount     DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    final_amount        DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    status              VARCHAR(20) NOT NULL DEFAULT 'DA_COC',
    cancelled_reason    VARCHAR(255),
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (end_time > start_time),
    CHECK (
        deposit_amount >= 0
        AND loaisan_amount >= 0
        AND overtime_amount >= 0
        AND service_amount >= 0
        AND discount_amount >= 0
        AND final_amount >= 0
    ),
    CHECK (status IN ('DA_COC', 'DANG_CHOI', 'HOAN_THANH', 'DA_HUY'))
);

INSERT INTO lichdats (
    id,
    lichdat_code,
    khachhang_id,
    nhanvien_id,
    loaisan_id,
    khuyenmai_id,
    start_time,
    end_time,
    actual_end_time,
    deposit_amount,
    loaisan_amount,
    overtime_amount,
    service_amount,
    discount_amount,
    final_amount,
    status,
    cancelled_reason,
    created_at,
    updated_at
)
SELECT id::uuid,
       ma_booking,
       NULLIF(khach_hang_id, '')::uuid,
       nhan_vien_id::uuid,
       loai_san_id::uuid,
       NULLIF(khuyen_mai_id, '')::uuid,
       ngay_dat + gio_bat_dau_dk,
       ngay_dat + gio_ket_thuc_dk,
       CASE WHEN gio_ket_thuc_tt IS NULL THEN NULL ELSE ngay_dat + gio_ket_thuc_tt END,
       tien_da_coc,
       tong_tien_san,
       phu_thu_lo_gio,
       tong_tien_dv,
       0.00,
       tong_tien_san + phu_thu_lo_gio + tong_tien_dv,
       trang_thai,
       NULL,
       CURRENT_TIMESTAMP,
       CURRENT_TIMESTAMP
FROM lich_dat_legacy;

ALTER TABLE lichdats
    ADD CONSTRAINT fk_lichdats_khachhang FOREIGN KEY (khachhang_id) REFERENCES khachhangs (id) ON DELETE SET NULL;

ALTER TABLE lichdats
    ADD CONSTRAINT no_overlapping_lichdat_per_loaisan
        EXCLUDE USING gist (
            loaisan_id WITH =,
            tsrange(start_time, end_time, '[)') WITH &&
        )
        WHERE (status IN ('DA_COC', 'DANG_CHOI'));

CREATE TABLE chi_tiet_dich_vu
(
    id              UUID PRIMARY KEY,
    lichdat_id      UUID NOT NULL REFERENCES lichdats (id) ON DELETE CASCADE,
    dich_vu_id      UUID NOT NULL REFERENCES dich_vu (id) ON DELETE RESTRICT,
    quantity        INT NOT NULL,
    unit_price      DECIMAL(12, 2) NOT NULL,
    note            VARCHAR(255),
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (quantity > 0),
    CHECK (unit_price >= 0)
);

INSERT INTO chi_tiet_dich_vu (id, lichdat_id, dich_vu_id, quantity, unit_price, note, created_at)
SELECT item.id::uuid,
       item.lich_dat_id::uuid,
       item.dich_vu_id::uuid,
       item.so_luong,
       item.don_gia,
       NULLIF(item.ghi_chu, ''),
       COALESCE(booking.created_at, CURRENT_TIMESTAMP)
FROM chi_tiet_dich_vu_legacy item
         LEFT JOIN lichdats booking ON booking.id = item.lich_dat_id::uuid;

CREATE TABLE thanhtoans
(
    id                  UUID PRIMARY KEY,
    lichdat_id          UUID NOT NULL REFERENCES lichdats (id) ON DELETE CASCADE,
    nhanvien_id         UUID NOT NULL REFERENCES nhanviens (id) ON DELETE RESTRICT,
    thanhtoan_type      VARCHAR(30) NOT NULL,
    thanhtoan_method    VARCHAR(20) NOT NULL,
    amount              DECIMAL(12, 2) NOT NULL,
    transaction_code    VARCHAR(100),
    status              VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    paid_at             TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (thanhtoan_type IN ('DAT_COC', 'THANH_TOAN_CUOI_BUOI', 'HOAN_TIEN')),
    CHECK (thanhtoan_method IN ('TIEN_MAT', 'CHUYEN_KHOAN', 'MOMO')),
    CHECK (amount >= 0),
    CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED'))
);

INSERT INTO thanhtoans (
    id,
    lichdat_id,
    nhanvien_id,
    thanhtoan_type,
    thanhtoan_method,
    amount,
    transaction_code,
    status,
    paid_at,
    created_at
)
SELECT id::uuid,
       lich_dat_id::uuid,
       nhan_vien_id::uuid,
       loai_giao_dich,
       phuong_thuc,
       so_tien,
       NULLIF(ma_giao_dich, ''),
       trang_thai,
       thoi_gian,
       CURRENT_TIMESTAMP
FROM thanh_toan_legacy;

CREATE INDEX idx_lichdats_khachhang ON lichdats (khachhang_id);
CREATE INDEX idx_lichdats_nhanvien ON lichdats (nhanvien_id);
CREATE INDEX idx_lichdats_loaisan_start_time ON lichdats (loaisan_id, start_time);
CREATE INDEX idx_lichdats_status ON lichdats (status);
CREATE INDEX idx_thanhtoans_lichdat ON thanhtoans (lichdat_id);
CREATE INDEX idx_chi_tiet_dich_vu_lichdat ON chi_tiet_dich_vu (lichdat_id);

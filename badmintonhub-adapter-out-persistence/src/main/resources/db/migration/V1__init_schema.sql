CREATE TABLE khach_hang
(
    id              VARCHAR(36) PRIMARY KEY,
    ten             VARCHAR(100) NOT NULL,
    so_dien_thoai   VARCHAR(15) UNIQUE NOT NULL,
    email           VARCHAR(150),
    mat_khau        VARCHAR(255),
    trang_thai      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT chk_khach_hang_trang_thai
        CHECK (trang_thai IN ('ACTIVE', 'BLACKLIST'))
);

CREATE TABLE khach_hang_vip
(
    khach_hang_id       VARCHAR(36) PRIMARY KEY,
    diem_tich_luy       INT NOT NULL DEFAULT 0,
    loai_the            VARCHAR(20) NOT NULL,
    tong_tien_da_chi    DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    CONSTRAINT fk_khach_hang_vip_khach_hang
        FOREIGN KEY (khach_hang_id) REFERENCES khach_hang (id) ON DELETE CASCADE,
    CONSTRAINT chk_khach_hang_vip_diem_tich_luy
        CHECK (diem_tich_luy >= 0),
    CONSTRAINT chk_khach_hang_vip_loai_the
        CHECK (loai_the IN ('SILVER', 'GOLD', 'PLATINUM')),
    CONSTRAINT chk_khach_hang_vip_tong_tien_da_chi
        CHECK (tong_tien_da_chi >= 0)
);

CREATE TABLE nhan_vien
(
    id              VARCHAR(36) PRIMARY KEY,
    ten             VARCHAR(100) NOT NULL,
    username        VARCHAR(50) UNIQUE NOT NULL,
    mat_khau        VARCHAR(255) NOT NULL,
    vai_tro         VARCHAR(20) NOT NULL,
    trang_thai      SMALLINT NOT NULL DEFAULT 1,
    CONSTRAINT chk_nhan_vien_vai_tro
        CHECK (vai_tro IN ('ADMIN', 'THU_NGAN', 'QUAN_LY')),
    CONSTRAINT chk_nhan_vien_trang_thai
        CHECK (trang_thai IN (0, 1))
);

CREATE TABLE loai_san
(
    id                      VARCHAR(36) PRIMARY KEY,
    ky_hieu_so_san          VARCHAR(20) UNIQUE NOT NULL,
    gia_co_ban_theo_gio     DECIMAL(12, 2) NOT NULL,
    vi_tri_text             VARCHAR(100),
    trang_thai_van_hanh     VARCHAR(20) NOT NULL DEFAULT 'SAN_SONG',
    CONSTRAINT chk_loai_san_gia
        CHECK (gia_co_ban_theo_gio > 0),
    CONSTRAINT chk_loai_san_trang_thai
        CHECK (trang_thai_van_hanh IN ('SAN_SONG', 'BAO_TRI_LUOI'))
);

CREATE TABLE khung_gio
(
    id              VARCHAR(36) PRIMARY KEY,
    gio_bat_dau     TIME NOT NULL,
    gio_ket_thuc    TIME NOT NULL,
    he_so_gia       DECIMAL(4, 2) NOT NULL DEFAULT 1.00,
    CONSTRAINT chk_khung_gio_time_range
        CHECK (gio_ket_thuc > gio_bat_dau),
    CONSTRAINT chk_khung_gio_he_so_gia
        CHECK (he_so_gia >= 0)
);

CREATE TABLE khuyen_mai
(
    id                  VARCHAR(36) PRIMARY KEY,
    ma_code             VARCHAR(20) UNIQUE NOT NULL,
    loai_giam_gia       VARCHAR(20) NOT NULL,
    gia_tri_giam        DECIMAL(12, 2) NOT NULL,
    so_luong_con_lai    INT NOT NULL,
    han_su_dung         TIMESTAMP NOT NULL,
    CONSTRAINT chk_khuyen_mai_loai_giam_gia
        CHECK (loai_giam_gia IN ('PERCENT', 'FIXED_AMOUNT')),
    CONSTRAINT chk_khuyen_mai_gia_tri_giam
        CHECK (gia_tri_giam >= 0),
    CONSTRAINT chk_khuyen_mai_so_luong_con_lai
        CHECK (so_luong_con_lai >= 0)
);

CREATE TABLE dich_vu
(
    id              VARCHAR(36) PRIMARY KEY,
    ten_dich_vu     VARCHAR(100) NOT NULL,
    loai_dich_vu    VARCHAR(20) NOT NULL,
    gia_ban         DECIMAL(12, 2) NOT NULL,
    ton_kho         INT NOT NULL DEFAULT 0,
    CONSTRAINT chk_dich_vu_loai_dich_vu
        CHECK (loai_dich_vu IN ('NUOC', 'THUE_VOT', 'DAN_LUOI', 'BAN_CAU')),
    CONSTRAINT chk_dich_vu_gia_ban
        CHECK (gia_ban >= 0),
    CONSTRAINT chk_dich_vu_ton_kho
        CHECK (ton_kho >= 0)
);

CREATE TABLE khach_hang_vip
(
    khachhang_id        UUID PRIMARY KEY,
    diem_tich_luy       INT NOT NULL DEFAULT 0,
    loai_the            VARCHAR(20) NOT NULL DEFAULT 'DONG',
    tong_tien_da_chi    DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_khach_hang_vip_khachhang
        FOREIGN KEY (khachhang_id) REFERENCES khachhangs (id) ON DELETE CASCADE,
    CONSTRAINT chk_khach_hang_vip_loai_the
        CHECK (loai_the IN ('DONG', 'BAC', 'VANG', 'BAC_KIM'))
);

CREATE INDEX idx_khach_hang_vip_loai_the ON khach_hang_vip (loai_the);

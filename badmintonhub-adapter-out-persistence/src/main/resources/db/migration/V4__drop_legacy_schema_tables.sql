-- Remove V1/V2 tables renamed to *_legacy during V3 alignment.
-- Active runtime schema is defined in V3; legacy copies are no longer referenced.

DROP TABLE IF EXISTS khach_hang_vip;

DROP TABLE IF EXISTS chi_tiet_dich_vu_legacy;
DROP TABLE IF EXISTS thanh_toan_legacy;
DROP TABLE IF EXISTS lich_dat_legacy;
DROP TABLE IF EXISTS dich_vu_legacy;
DROP TABLE IF EXISTS khuyen_mai_legacy;
DROP TABLE IF EXISTS khung_gio_legacy;
DROP TABLE IF EXISTS loai_san_legacy;
DROP TABLE IF EXISTS nhan_vien_legacy;
DROP TABLE IF EXISTS khach_hang_legacy;

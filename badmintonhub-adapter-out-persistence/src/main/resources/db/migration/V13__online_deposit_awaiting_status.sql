-- Đặt sân online phải cọc trước: thêm trạng thái CHO_COC (đang giữ chỗ, chờ chuyển khoản cọc).

-- 1. Ràng buộc trạng thái: tìm theo định nghĩa vì CHECK cũ không đặt tên.
DO
$$
    DECLARE
        constraint_name text;
    BEGIN
        FOR constraint_name IN
            SELECT con.conname
            FROM pg_constraint con
                     JOIN pg_class rel ON rel.oid = con.conrelid
            WHERE rel.relname = 'lichdats'
              AND con.contype = 'c'
              AND pg_get_constraintdef(con.oid) LIKE '%status%DA_COC%'
            LOOP
                EXECUTE format('ALTER TABLE lichdats DROP CONSTRAINT %I', constraint_name);
            END LOOP;
    END
$$;

ALTER TABLE lichdats
    ADD CONSTRAINT chk_lichdats_status
        CHECK (status IN ('CHO_COC', 'DA_COC', 'DANG_CHOI', 'HOAN_THANH', 'DA_HUY'));

-- 2. Đơn đang chờ cọc vẫn giữ khung giờ: không ai được đặt chồng lên trong lúc khách chuyển khoản.
ALTER TABLE lichdats
    DROP CONSTRAINT IF EXISTS no_overlapping_lichdat_per_loaisan;

ALTER TABLE lichdats
    ADD CONSTRAINT no_overlapping_lichdat_per_loaisan
        EXCLUDE USING gist (
            loaisan_id WITH =,
            tsrange(start_time, end_time, '[)') WITH &&
        )
        WHERE (status IN ('CHO_COC', 'DA_COC', 'DANG_CHOI'));

-- 3. Job tự hủy đơn quá hạn cọc quét theo (status, created_at).
CREATE INDEX IF NOT EXISTS idx_lichdats_status_created_at ON lichdats (status, created_at);

-- 4. Intent thanh toán của đơn bị hủy vì quá hạn được đánh dấu EXPIRED.
ALTER TABLE payment_intents
    DROP CONSTRAINT IF EXISTS chk_payment_intents_status;

ALTER TABLE payment_intents
    ADD CONSTRAINT chk_payment_intents_status
        CHECK (status IN ('PENDING', 'CONFIRMED', 'FAILED', 'EXPIRED'));

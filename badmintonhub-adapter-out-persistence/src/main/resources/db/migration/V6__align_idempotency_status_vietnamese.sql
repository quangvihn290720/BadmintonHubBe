UPDATE idempotency_keys SET status = 'HOAN_THANH' WHERE status = 'COMPLETED';
UPDATE idempotency_keys SET status = 'DANG_XU_LY' WHERE status = 'PROCESSING';
UPDATE idempotency_keys SET status = 'THAT_BAI' WHERE status = 'FAILED';

ALTER TABLE idempotency_keys DROP CONSTRAINT IF EXISTS chk_idempotency_keys_status;

ALTER TABLE idempotency_keys
    ADD CONSTRAINT chk_idempotency_keys_status
        CHECK (status IN ('DANG_XU_LY', 'HOAN_THANH', 'THAT_BAI'));

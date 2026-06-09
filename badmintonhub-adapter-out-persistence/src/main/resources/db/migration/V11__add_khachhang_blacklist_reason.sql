ALTER TABLE khachhangs
    ADD COLUMN IF NOT EXISTS blacklist_reason VARCHAR(500);

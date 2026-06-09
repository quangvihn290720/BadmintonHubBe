ALTER TABLE lichdats
    ADD COLUMN khung_gio_id UUID,
    ADD COLUMN he_so_gia_snapshot DECIMAL(4, 2) NOT NULL DEFAULT 1.00;

ALTER TABLE lichdats
    ADD CONSTRAINT fk_lichdats_khung_gio
        FOREIGN KEY (khung_gio_id) REFERENCES khung_gio (id) ON DELETE SET NULL;

CREATE INDEX idx_lichdats_khung_gio_id ON lichdats (khung_gio_id);

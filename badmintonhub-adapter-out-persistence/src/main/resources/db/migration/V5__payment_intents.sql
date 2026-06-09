CREATE TABLE payment_intents
(
    id              UUID PRIMARY KEY,
    lichdat_id      UUID           NOT NULL,
    amount          DECIMAL(12, 2) NOT NULL,
    status          VARCHAR(30)    NOT NULL,
    qr_payload      VARCHAR(500)   NOT NULL,
    webhook_secret  VARCHAR(100)   NOT NULL,
    created_at      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    confirmed_at    TIMESTAMP,
    CONSTRAINT fk_payment_intents_lichdat
        FOREIGN KEY (lichdat_id) REFERENCES lichdats (id) ON DELETE RESTRICT,
    CONSTRAINT chk_payment_intents_amount
        CHECK (amount > 0),
    CONSTRAINT chk_payment_intents_status
        CHECK (status IN ('PENDING', 'CONFIRMED', 'FAILED'))
);

CREATE INDEX idx_payment_intents_lichdat_id ON payment_intents (lichdat_id);

CREATE
EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE price_rules
(
    id             UUID PRIMARY KEY,
    name           VARCHAR(100)  NOT NULL,
    start_time     TIME          NOT NULL,
    end_time       TIME          NOT NULL,
    multiplier     DECIMAL(5, 2) NOT NULL DEFAULT 1.00,
    effective_from DATE          NOT NULL,
    effective_to   DATE,
    status         VARCHAR(30)   NOT NULL,
    created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_price_rules_time_range
        CHECK (start_time < end_time),

    CONSTRAINT chk_price_rules_multiplier
        CHECK (multiplier > 0),

    CONSTRAINT chk_price_rules_status
        CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE promotions
(
    id                 UUID PRIMARY KEY,
    code               VARCHAR(50) UNIQUE NOT NULL,
    discount_type      VARCHAR(30)        NOT NULL,
    discount_value     DECIMAL(12, 2)     NOT NULL,
    remaining_quantity INT                NOT NULL,
    expired_at         TIMESTAMP          NOT NULL,
    status             VARCHAR(30)        NOT NULL,
    created_at         TIMESTAMP          NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP          NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_promotions_discount_type
        CHECK (discount_type IN ('PERCENTAGE', 'FIXED_AMOUNT')),

    CONSTRAINT chk_promotions_discount_value
        CHECK (discount_value > 0),

    CONSTRAINT chk_promotions_remaining_quantity
        CHECK (remaining_quantity >= 0),

    CONSTRAINT chk_promotions_status
        CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE service_items
(
    id             UUID PRIMARY KEY,
    name           VARCHAR(100)   NOT NULL,
    type           VARCHAR(30)    NOT NULL,
    price          DECIMAL(12, 2) NOT NULL,
    stock_quantity INT            NOT NULL DEFAULT 0,
    status         VARCHAR(30)    NOT NULL,
    created_at     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_service_items_type
        CHECK (type IN ('DRINK', 'RACKET_RENTAL', 'STRING_REPAIR', 'SHUTTLECOCK')),

    CONSTRAINT chk_service_items_price
        CHECK (price >= 0),

    CONSTRAINT chk_service_items_stock_quantity
        CHECK (stock_quantity >= 0),

    CONSTRAINT chk_service_items_status
        CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE bookings
(
    id               UUID PRIMARY KEY,
    booking_code     VARCHAR(30) UNIQUE NOT NULL,

    customer_id      UUID,
    employee_id      UUID               NOT NULL,
    court_id         UUID               NOT NULL,
    promotion_id     UUID,

    start_time       TIMESTAMP          NOT NULL,
    end_time         TIMESTAMP          NOT NULL,
    actual_end_time  TIMESTAMP,

    deposit_amount   DECIMAL(12, 2)     NOT NULL DEFAULT 0,
    court_amount     DECIMAL(12, 2)     NOT NULL DEFAULT 0,
    overtime_amount  DECIMAL(12, 2)     NOT NULL DEFAULT 0,
    service_amount   DECIMAL(12, 2)     NOT NULL DEFAULT 0,
    discount_amount  DECIMAL(12, 2)     NOT NULL DEFAULT 0,
    final_amount     DECIMAL(12, 2)     NOT NULL DEFAULT 0,

    status           VARCHAR(30)        NOT NULL,

    cancelled_reason VARCHAR(255),
    created_at       TIMESTAMP          NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP          NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_bookings_customer
        FOREIGN KEY (customer_id) REFERENCES customers (id),

    CONSTRAINT fk_bookings_employee
        FOREIGN KEY (employee_id) REFERENCES employees (id),

    CONSTRAINT fk_bookings_court
        FOREIGN KEY (court_id) REFERENCES courts (id),

    CONSTRAINT fk_bookings_promotion
        FOREIGN KEY (promotion_id) REFERENCES promotions (id),

    CONSTRAINT chk_bookings_time_range
        CHECK (start_time < end_time),

    CONSTRAINT chk_bookings_amounts
        CHECK (
            deposit_amount >= 0
                AND court_amount >= 0
                AND overtime_amount >= 0
                AND service_amount >= 0
                AND discount_amount >= 0
                AND final_amount >= 0
            ),

    CONSTRAINT chk_bookings_status
        CHECK (
            status IN (
                       'PENDING_DEPOSIT',
                       'DEPOSITED',
                       'PLAYING',
                       'COMPLETED',
                       'CANCELLED',
                       'NO_SHOW',
                       'DEBT'
                )
            )
);

ALTER TABLE bookings
    ADD CONSTRAINT no_overlapping_booking_per_court EXCLUDE USING gist (
    court_id WITH =,
    tsrange(start_time, end_time, '[)') WITH &&
)
WHERE (
    status IN ('PENDING_DEPOSIT', 'DEPOSITED', 'PLAYING')
);

CREATE TABLE booking_price_snapshots
(
    id                  UUID PRIMARY KEY,
    booking_id          UUID           NOT NULL,
    price_rule_id       UUID,
    from_time           TIMESTAMP      NOT NULL,
    to_time             TIMESTAMP      NOT NULL,
    base_price_per_hour DECIMAL(12, 2) NOT NULL,
    multiplier          DECIMAL(5, 2)  NOT NULL,
    amount              DECIMAL(12, 2) NOT NULL,

    CONSTRAINT fk_booking_price_snapshots_booking
        FOREIGN KEY (booking_id) REFERENCES bookings (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_booking_price_snapshots_price_rule
        FOREIGN KEY (price_rule_id) REFERENCES price_rules (id),

    CONSTRAINT chk_booking_price_snapshots_time_range
        CHECK (from_time < to_time),

    CONSTRAINT chk_booking_price_snapshots_amounts
        CHECK (
            base_price_per_hour >= 0
                AND multiplier > 0
                AND amount >= 0
            )
);

CREATE TABLE booking_service_items
(
    id              UUID PRIMARY KEY,
    booking_id      UUID           NOT NULL,
    service_item_id UUID           NOT NULL,
    quantity        INT            NOT NULL,
    unit_price      DECIMAL(12, 2) NOT NULL,
    note            VARCHAR(255),
    created_at      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_booking_service_items_booking
        FOREIGN KEY (booking_id) REFERENCES bookings (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_booking_service_items_service_item
        FOREIGN KEY (service_item_id) REFERENCES service_items (id),

    CONSTRAINT chk_booking_service_items_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_booking_service_items_unit_price
        CHECK (unit_price >= 0)
);

CREATE TABLE payments
(
    id               UUID PRIMARY KEY,
    booking_id       UUID           NOT NULL,
    employee_id      UUID           NOT NULL,

    payment_type     VARCHAR(30)    NOT NULL,
    payment_method   VARCHAR(30)    NOT NULL,
    amount           DECIMAL(12, 2) NOT NULL,
    transaction_code VARCHAR(100),
    status           VARCHAR(30)    NOT NULL,
    paid_at          TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_payments_booking
        FOREIGN KEY (booking_id) REFERENCES bookings (id),

    CONSTRAINT fk_payments_employee
        FOREIGN KEY (employee_id) REFERENCES employees (id),

    CONSTRAINT chk_payments_type
        CHECK (
            payment_type IN (
                             'DEPOSIT',
                             'FINAL_PAYMENT',
                             'REFUND',
                             'DEBT_PAYMENT'
                )
            ),

    CONSTRAINT chk_payments_method
        CHECK (
            payment_method IN (
                               'CASH',
                               'BANK_TRANSFER',
                               'MOMO',
                               'QR_CODE'
                )
            ),

    CONSTRAINT chk_payments_amount
        CHECK (amount > 0),

    CONSTRAINT chk_payments_status
        CHECK (
            status IN (
                       'PENDING',
                       'SUCCESS',
                       'FAILED',
                       'REFUNDED'
                )
            )
);

CREATE TABLE idempotency_keys
(
    id            UUID PRIMARY KEY,
    request_key   VARCHAR(100) UNIQUE NOT NULL,
    request_hash  VARCHAR(255)        NOT NULL,
    response_body TEXT,
    status_code   INT,
    status        VARCHAR(30)         NOT NULL,
    created_at    TIMESTAMP           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expired_at    TIMESTAMP           NOT NULL,

    CONSTRAINT chk_idempotency_keys_status
        CHECK (status IN ('PROCESSING', 'COMPLETED', 'FAILED'))
);

CREATE TABLE outbox_events
(
    id             UUID PRIMARY KEY,
    aggregate_type VARCHAR(100) NOT NULL,
    aggregate_id   UUID         NOT NULL,
    event_type     VARCHAR(100) NOT NULL,
    payload        JSONB        NOT NULL,
    status         VARCHAR(30)  NOT NULL,
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at   TIMESTAMP,

    CONSTRAINT chk_outbox_events_status
        CHECK (status IN ('PENDING', 'PUBLISHED', 'FAILED'))
);

CREATE TABLE audit_logs
(
    id          UUID PRIMARY KEY,
    actor_id    UUID,
    action      VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id   UUID,
    old_value   JSONB,
    new_value   JSONB,
    ip_address  VARCHAR(100),
    user_agent  VARCHAR(255),
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_bookings_court_time
    ON bookings (court_id, start_time, end_time);

CREATE INDEX idx_bookings_customer
    ON bookings (customer_id);

CREATE INDEX idx_bookings_status
    ON bookings (status);

CREATE INDEX idx_payments_booking
    ON payments (booking_id);

CREATE INDEX idx_booking_service_items_booking
    ON booking_service_items (booking_id);

CREATE INDEX idx_audit_logs_entity
    ON audit_logs (entity_type, entity_id);

CREATE INDEX idx_outbox_events_status
    ON outbox_events (status, created_at);

CREATE INDEX idx_idempotency_keys_request_key
    ON idempotency_keys (request_key);
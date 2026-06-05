CREATE TABLE employees
(
    id            UUID PRIMARY KEY,
    full_name     VARCHAR(100)       NOT NULL,
    username      VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255)       NOT NULL,
    role          VARCHAR(30)        NOT NULL,
    status        VARCHAR(30)        NOT NULL,
    created_at    TIMESTAMP          NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP          NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE customers
(
    id           UUID PRIMARY KEY,
    full_name    VARCHAR(100)       NOT NULL,
    phone_number VARCHAR(20) UNIQUE NOT NULL,
    email        VARCHAR(150),
    status       VARCHAR(30)        NOT NULL,
    created_at   TIMESTAMP          NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP          NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE courts
(
    id                  UUID PRIMARY KEY,
    code                VARCHAR(20) UNIQUE NOT NULL,
    base_price_per_hour DECIMAL(12, 2)     NOT NULL CHECK (base_price_per_hour > 0),
    location_note       VARCHAR(100),
    status              VARCHAR(30)        NOT NULL,
    created_at          TIMESTAMP          NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP          NOT NULL DEFAULT CURRENT_TIMESTAMP
);
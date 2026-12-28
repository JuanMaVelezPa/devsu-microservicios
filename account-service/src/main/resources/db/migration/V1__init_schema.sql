CREATE TABLE customer_reference (
    id              BIGINT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    identification  VARCHAR(20) NOT NULL,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    synced_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_customer_reference_identification UNIQUE (identification)
);

CREATE TABLE account (
    id              BIGSERIAL PRIMARY KEY,
    customer_id     BIGINT NOT NULL REFERENCES customer_reference (id),
    account_number  VARCHAR(20) NOT NULL,
    account_type    VARCHAR(20) NOT NULL,
    balance         DECIMAL(12, 2) NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_account_number UNIQUE (account_number),
    CONSTRAINT chk_account_type CHECK (account_type IN ('SAVINGS', 'CHECKING')),
    CONSTRAINT chk_account_balance CHECK (balance >= 0),
    CONSTRAINT chk_account_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE transaction (
    id             BIGSERIAL PRIMARY KEY,
    account_id     BIGINT NOT NULL REFERENCES account (id),
    date           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    type           VARCHAR(20) NOT NULL,
    amount         DECIMAL(12, 2) NOT NULL,
    balance_after  DECIMAL(12, 2) NOT NULL,
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_transaction_type CHECK (type IN ('DEPOSIT', 'WITHDRAWAL')),
    CONSTRAINT chk_transaction_amount CHECK (amount <> 0),
    CONSTRAINT chk_transaction_balance_after CHECK (balance_after >= 0)
);

CREATE INDEX idx_transaction_account_date ON transaction (account_id, date);

CREATE TABLE processed_event (
    event_id      UUID PRIMARY KEY,
    processed_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Event Bank - DDL, without sample data
-- PostgreSQL: eventbank | schemas: customer, account

CREATE SCHEMA IF NOT EXISTS customer;
CREATE SCHEMA IF NOT EXISTS account;

-- ---------------------------------------------------------------------------
-- Schema customer (customer-service)
-- ---------------------------------------------------------------------------

CREATE TABLE customer.person (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    gender          VARCHAR(20),
    age             INTEGER CHECK (age IS NULL OR (age >= 0 AND age <= 150)),
    identification  VARCHAR(20) NOT NULL,
    address         VARCHAR(255),
    phone           VARCHAR(20),
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_person_identification UNIQUE (identification)
);

CREATE TABLE customer.customer (
    id        BIGINT PRIMARY KEY REFERENCES customer.person (id) ON DELETE CASCADE,
    password  VARCHAR(255) NOT NULL,
    active    BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE customer.outbox_event (
    id              UUID PRIMARY KEY,
    aggregate_type  VARCHAR(50) NOT NULL,
    aggregate_id    BIGINT NOT NULL,
    event_type      VARCHAR(50) NOT NULL,
    payload         JSONB NOT NULL,
    correlation_id  UUID,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at    TIMESTAMP
);

CREATE INDEX idx_outbox_pending ON customer.outbox_event (created_at)
    WHERE published_at IS NULL;

-- ---------------------------------------------------------------------------
-- Schema account (account-service)
-- ---------------------------------------------------------------------------

CREATE TABLE account.customer_reference (
    id              BIGINT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    identification  VARCHAR(20) NOT NULL,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    synced_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_customer_reference_identification UNIQUE (identification)
);

CREATE TABLE account.account (
    id              BIGSERIAL PRIMARY KEY,
    customer_id     BIGINT NOT NULL REFERENCES account.customer_reference (id),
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

CREATE TABLE account.transaction (
    id             BIGSERIAL PRIMARY KEY,
    account_id     BIGINT NOT NULL REFERENCES account.account (id),
    date           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    type           VARCHAR(20) NOT NULL,
    amount         DECIMAL(12, 2) NOT NULL,
    balance_after  DECIMAL(12, 2) NOT NULL,
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_transaction_type CHECK (type IN ('DEPOSIT', 'WITHDRAWAL')),
    CONSTRAINT chk_transaction_amount CHECK (amount <> 0),
    CONSTRAINT chk_transaction_balance_after CHECK (balance_after >= 0)
);

CREATE INDEX idx_transaction_account_date ON account.transaction (account_id, date);

CREATE TABLE account.processed_event (
    event_id      UUID PRIMARY KEY,
    processed_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

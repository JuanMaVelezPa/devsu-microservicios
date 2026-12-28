CREATE TABLE person (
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

CREATE TABLE customer (
    id        BIGINT PRIMARY KEY REFERENCES person (id) ON DELETE CASCADE,
    password  VARCHAR(255) NOT NULL,
    active    BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE outbox_event (
    id              UUID PRIMARY KEY,
    aggregate_type  VARCHAR(50) NOT NULL,
    aggregate_id    BIGINT NOT NULL,
    event_type      VARCHAR(50) NOT NULL,
    payload         JSONB NOT NULL,
    correlation_id  UUID,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at    TIMESTAMP
);

CREATE INDEX idx_outbox_pending ON outbox_event (created_at)
    WHERE published_at IS NULL;

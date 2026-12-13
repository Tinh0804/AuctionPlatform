ALTER TABLE auctions
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE wallets
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

CREATE UNIQUE INDEX IF NOT EXISTS ux_auction_records_auction_rank
    ON auction_records (auction_id, winning_rank)
    WHERE winning_rank IS NOT NULL;

CREATE TABLE IF NOT EXISTS processed_events (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL,
    consumer_name VARCHAR(120) NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    processed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ux_processed_events_event_consumer UNIQUE (event_id, consumer_name)
);

CREATE TABLE IF NOT EXISTS dead_letter_events (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    consumer_name VARCHAR(120) NOT NULL,
    payload TEXT,
    error_message TEXT,
    retry_count INT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DEAD',
    correlation_id VARCHAR(64),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE auctions
    ADD COLUMN IF NOT EXISTS reserve_price DECIMAL(18, 2),
    ADD COLUMN IF NOT EXISTS buy_now_price DECIMAL(18, 2);

ALTER TABLE transactions
    ADD COLUMN IF NOT EXISTS balance_after DECIMAL(18, 2);

CREATE UNIQUE INDEX IF NOT EXISTS ux_transactions_gateway_tx
    ON transactions (gateway_provider, gateway_tx_id)
    WHERE gateway_tx_id IS NOT NULL;

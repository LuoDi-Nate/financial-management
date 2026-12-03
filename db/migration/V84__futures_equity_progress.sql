CREATE TABLE futures_equity_progress (
    account_id BIGINT NOT NULL PRIMARY KEY,
    family_id BIGINT NOT NULL,
    anchor_date DATE NOT NULL,
    anchor_notional DECIMAL(28,4) NOT NULL,
    settled_anchor BOOLEAN NOT NULL,
    covered_trades VARCHAR(64) NOT NULL,
    applied_net DECIMAL(18,2) NOT NULL DEFAULT 0,
    valuation_date DATE,
    price_mode VARCHAR(16),
    paused BOOLEAN NOT NULL DEFAULT FALSE,
    KEY ix_futures_equity_family (family_id, account_id)
);

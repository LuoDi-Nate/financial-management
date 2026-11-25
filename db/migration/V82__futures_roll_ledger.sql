CREATE TABLE futures_roll_book (
    account_id BIGINT NOT NULL PRIMARY KEY,
    family_id BIGINT NOT NULL,
    revision BIGINT NOT NULL DEFAULT 1,
    book_json JSON NOT NULL,
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    KEY idx_futures_roll_family (family_id, account_id)
);

CREATE TABLE futures_roll_market_day (
    trade_date DATE NOT NULL PRIMARY KEY,
    market_json JSON NOT NULL,
    fetched_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
);

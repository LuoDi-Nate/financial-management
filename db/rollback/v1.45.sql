-- Older applications can adjust the shared account snapshot without updating the valuation checkpoint.
SET @pause_equity = IF(EXISTS(SELECT 1 FROM information_schema.tables
    WHERE table_schema=DATABASE() AND table_name='futures_equity_progress'),
    'UPDATE futures_equity_progress SET paused=TRUE', 'SELECT 1');
PREPARE pause_equity FROM @pause_equity;
EXECUTE pause_equity;
DEALLOCATE PREPARE pause_equity;

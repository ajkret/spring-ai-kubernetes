-- Update default polling interval from 1 minute (60s) to 10 minutes (600s)
-- to stay comfortably within free-tier API rate limits (brapi.dev, CoinGecko, etc.).
ALTER TABLE tracked_instrument
    ALTER COLUMN poll_interval_seconds SET DEFAULT 600;

UPDATE tracked_instrument
SET poll_interval_seconds = 600
WHERE poll_interval_seconds = 60;

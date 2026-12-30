-- Enable pgvector extension for future RAG / Long-Term Memory vector_store
CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS tracked_instrument (
    id BIGSERIAL PRIMARY KEY,
    symbol VARCHAR(64) NOT NULL UNIQUE,
    display_name VARCHAR(128) NOT NULL,
    category VARCHAR(32) NOT NULL,
    source_api VARCHAR(32) NOT NULL,
    unit VARCHAR(16) NOT NULL,
    poll_interval_seconds INT NOT NULL DEFAULT 60,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS rate_snapshot (
    id BIGSERIAL PRIMARY KEY,
    instrument_id BIGINT NOT NULL REFERENCES tracked_instrument(id) ON DELETE CASCADE,
    rate_value NUMERIC(20, 6) NOT NULL,
    change_24h NUMERIC(10, 4),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_rate_snapshot_instrument_recorded
    ON rate_snapshot (instrument_id, recorded_at DESC);

-- Seed two starter instruments so the dashboard renders panels immediately on first boot.
-- Remove or replace via the Agent once your MCP tools are implemented.
INSERT INTO tracked_instrument (symbol, display_name, category, source_api, unit, poll_interval_seconds)
VALUES
    ('SELIC', 'SELIC Rate (Brazil)', 'MACRO_BR', 'BRASIL_API', '% p.a.', 60),
    ('IPCA', 'IPCA Inflation (Brazil)', 'MACRO_BR', 'BRASIL_API', '% p.a.', 60)
ON CONFLICT (symbol) DO NOTHING;

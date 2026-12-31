-- NEGM NEWS API Gateway (Cloudflare D1 - Free Tier)
-- Stores ONLY SHA-256 hashes of NS_ keys — plaintext keys are NEVER persisted.

CREATE TABLE IF NOT EXISTS api_keys (
  user_uid TEXT PRIMARY KEY,
  key_hash TEXT NOT NULL UNIQUE,
  key_prefix TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'revoked')),
  created_at INTEGER NOT NULL,
  revoked_at INTEGER
);

CREATE INDEX IF NOT EXISTS idx_api_keys_hash_status
  ON api_keys (key_hash, status);

CREATE TABLE IF NOT EXISTS rate_limits (
  key_hash TEXT NOT NULL,
  window_minute INTEGER NOT NULL,
  count INTEGER NOT NULL DEFAULT 0,
  PRIMARY KEY (key_hash, window_minute)
);

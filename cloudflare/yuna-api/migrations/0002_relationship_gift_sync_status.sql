CREATE TABLE IF NOT EXISTS relationship_gift_sync_state (
  id TEXT PRIMARY KEY NOT NULL CHECK (id = 'singleton'),
  last_attempt_at INTEGER,
  last_success_at INTEGER,
  last_synced_count INTEGER NOT NULL DEFAULT 0,
  last_error TEXT
);

INSERT OR IGNORE INTO relationship_gift_sync_state
  (id, last_attempt_at, last_success_at, last_synced_count, last_error)
VALUES ('singleton', NULL, NULL, 0, NULL);

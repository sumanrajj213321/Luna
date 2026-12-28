CREATE TABLE IF NOT EXISTS couple_blessing_events (
  gift_id TEXT PRIMARY KEY NOT NULL,
  pair_id TEXT NOT NULL,
  sender_id TEXT NOT NULL,
  recipient_id TEXT NOT NULL,
  coin_cost INTEGER NOT NULL CHECK (coin_cost > 0),
  gift_name TEXT NOT NULL DEFAULT 'Gift',
  gift_image_url TEXT NOT NULL DEFAULT '',
  processed_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_couple_blessings_pair_date
  ON couple_blessing_events(pair_id, processed_at DESC);

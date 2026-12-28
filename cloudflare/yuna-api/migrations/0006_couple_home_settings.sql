CREATE TABLE IF NOT EXISTS couple_home_settings (
  pair_id TEXT PRIMARY KEY NOT NULL,
  cover_image_url TEXT NOT NULL DEFAULT '',
  updated_by TEXT NOT NULL,
  updated_at INTEGER NOT NULL
);

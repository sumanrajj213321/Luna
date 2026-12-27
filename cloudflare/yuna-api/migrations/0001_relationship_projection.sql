-- Read-optimized projection for the BFF/relationship list.
-- Source-of-truth relationship mutations remain in Firestore until an
-- authenticated write API and a verified backfill/cutover are completed.
CREATE TABLE IF NOT EXISTS public_profiles (
  user_id TEXT PRIMARY KEY NOT NULL,
  username TEXT NOT NULL DEFAULT 'Yuna user',
  avatar_url TEXT NOT NULL DEFAULT '',
  account_status TEXT NOT NULL DEFAULT 'ACTIVE',
  updated_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS relationship_public_tags (
  tag_id TEXT PRIMARY KEY NOT NULL,
  user_a TEXT NOT NULL,
  user_b TEXT NOT NULL,
  tag_type TEXT NOT NULL CHECK (tag_type IN ('COUPLE','BRO','BESTIE','CONFIDANT')),
  status TEXT NOT NULL DEFAULT 'ACTIVE',
  intimacy_points INTEGER NOT NULL DEFAULT 0 CHECK (intimacy_points >= 0),
  started_at INTEGER,
  updated_at INTEGER NOT NULL,
  CHECK (user_a <> user_b)
);

CREATE INDEX IF NOT EXISTS idx_relationship_tags_user_a_status
  ON relationship_public_tags(user_a, status, updated_at DESC);
CREATE INDEX IF NOT EXISTS idx_relationship_tags_user_b_status
  ON relationship_public_tags(user_b, status, updated_at DESC);

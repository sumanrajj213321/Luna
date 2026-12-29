-- Allow a user to hold separate non-Couple relationship tags with multiple friends.
-- Couple exclusivity remains enforced by relationship_couple_locks (one row per user).
PRAGMA foreign_keys = OFF;

CREATE TABLE relationship_links_v2 (
  user_id TEXT NOT NULL,
  partner_id TEXT NOT NULL,
  tag_type TEXT NOT NULL CHECK (tag_type IN ('COUPLE','BRO','BESTIE','CONFIDANT')),
  ring_id TEXT,
  started_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL,
  CHECK(user_id <> partner_id),
  PRIMARY KEY(user_id, partner_id, tag_type)
);

INSERT OR REPLACE INTO relationship_links_v2
  (user_id, partner_id, tag_type, ring_id, started_at, updated_at)
SELECT user_id, partner_id, tag_type, ring_id, started_at, updated_at
FROM relationship_links;

DROP TABLE relationship_links;
ALTER TABLE relationship_links_v2 RENAME TO relationship_links;

CREATE INDEX IF NOT EXISTS idx_relationship_links_partner
  ON relationship_links(partner_id);
PRAGMA foreign_keys = ON;

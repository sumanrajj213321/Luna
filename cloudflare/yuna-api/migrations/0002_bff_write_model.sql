-- BFF write-side storage. Kept additive so existing read projection remains compatible.
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS relationship_pairs (
  pair_id TEXT PRIMARY KEY NOT NULL,
  user_a TEXT NOT NULL,
  user_b TEXT NOT NULL,
  total_gift_coins INTEGER NOT NULL DEFAULT 0 CHECK (total_gift_coins >= 0),
  familiarity_points INTEGER NOT NULL DEFAULT 0 CHECK (familiarity_points >= 0),
  intimacy_level INTEGER NOT NULL DEFAULT 0 CHECK (intimacy_level >= 0),
  active_tag_type TEXT,
  tag_status TEXT NOT NULL DEFAULT 'NONE'
    CHECK (tag_status IN ('NONE','PENDING','WAITING_FAMILIARITY','ACTIVE','ENDED')),
  pending_invite_id TEXT,
  pending_inviter_id TEXT,
  pending_invited_to TEXT,
  accepted_tag_type TEXT,
  ring_id TEXT,
  cooldown_until INTEGER,
  updated_at INTEGER NOT NULL,
  CHECK (user_a <> user_b)
);
CREATE UNIQUE INDEX IF NOT EXISTS idx_relationship_pairs_users
  ON relationship_pairs(user_a, user_b);
CREATE INDEX IF NOT EXISTS idx_relationship_pairs_pending
  ON relationship_pairs(pending_invited_to, tag_status, updated_at DESC);

CREATE TABLE IF NOT EXISTS relationship_invites (
  invite_id TEXT PRIMARY KEY NOT NULL,
  pair_id TEXT NOT NULL,
  inviter_id TEXT NOT NULL,
  invited_to TEXT NOT NULL,
  tag_type TEXT NOT NULL CHECK (tag_type IN ('COUPLE','BRO','BESTIE','CONFIDANT')),
  ring_id TEXT,
  proposal_message TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'PENDING'
    CHECK (status IN ('PENDING','ACCEPTED','REJECTED','EXPIRED','CANCELLED')),
  created_at INTEGER NOT NULL,
  expires_at INTEGER NOT NULL,
  responded_at INTEGER,
  FOREIGN KEY(pair_id) REFERENCES relationship_pairs(pair_id)
);
CREATE INDEX IF NOT EXISTS idx_relationship_invites_inbox
  ON relationship_invites(invited_to, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_relationship_invites_sender
  ON relationship_invites(inviter_id, created_at DESC);

CREATE TABLE IF NOT EXISTS relationship_proposal_limits (
  inviter_id TEXT NOT NULL,
  invited_to TEXT NOT NULL,
  invite_id TEXT NOT NULL,
  sent_at INTEGER NOT NULL,
  PRIMARY KEY(inviter_id, invited_to)
);

CREATE TABLE IF NOT EXISTS relationship_couple_locks (
  user_id TEXT PRIMARY KEY NOT NULL,
  partner_id TEXT NOT NULL,
  pair_id TEXT NOT NULL,
  created_at INTEGER NOT NULL,
  CHECK(user_id <> partner_id)
);
CREATE INDEX IF NOT EXISTS idx_relationship_couple_locks_pair
  ON relationship_couple_locks(pair_id);

CREATE TABLE IF NOT EXISTS relationship_links (
  user_id TEXT PRIMARY KEY NOT NULL,
  partner_id TEXT NOT NULL,
  tag_type TEXT NOT NULL CHECK (tag_type IN ('COUPLE','BRO','BESTIE','CONFIDANT')),
  ring_id TEXT,
  started_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL,
  CHECK(user_id <> partner_id)
);
CREATE INDEX IF NOT EXISTS idx_relationship_links_partner
  ON relationship_links(partner_id);

CREATE TABLE IF NOT EXISTS relationship_gift_events (
  gift_id TEXT PRIMARY KEY NOT NULL,
  pair_id TEXT NOT NULL,
  sender_id TEXT NOT NULL,
  recipient_id TEXT NOT NULL,
  coin_cost INTEGER NOT NULL CHECK (coin_cost > 0),
  processed_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS user_wallets (
  user_id TEXT PRIMARY KEY NOT NULL,
  coin_balance INTEGER NOT NULL DEFAULT 0 CHECK (coin_balance >= 0),
  updated_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS user_relationship_rings (
  user_id TEXT NOT NULL,
  ring_id TEXT NOT NULL,
  purchased_at INTEGER NOT NULL,
  PRIMARY KEY(user_id, ring_id)
);

CREATE TABLE IF NOT EXISTS relationship_notification_outbox (
  notification_id TEXT PRIMARY KEY NOT NULL,
  recipient_id TEXT NOT NULL,
  sender_id TEXT NOT NULL,
  notification_type TEXT NOT NULL,
  payload_json TEXT NOT NULL DEFAULT '{}',
  created_at INTEGER NOT NULL,
  delivered_at INTEGER
);
CREATE INDEX IF NOT EXISTS idx_relationship_notification_inbox
  ON relationship_notification_outbox(recipient_id, created_at DESC);

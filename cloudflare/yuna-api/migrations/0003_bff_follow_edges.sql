-- Follow-edge projection required to authorize BFF invitations in D1.
CREATE TABLE IF NOT EXISTS user_follows (
  follower_id TEXT NOT NULL,
  followed_id TEXT NOT NULL,
  created_at INTEGER NOT NULL,
  PRIMARY KEY(follower_id, followed_id),
  CHECK(follower_id <> followed_id)
);
CREATE INDEX IF NOT EXISTS idx_user_follows_followed
  ON user_follows(followed_id, follower_id);

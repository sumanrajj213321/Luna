-- Speed up D1 inbox message pagination without changing message ordering.
-- Keep the expression identical to the Worker query's chronology expression.
CREATE INDEX IF NOT EXISTS idx_app_messages_parent_created_id
  ON app_documents(
    parent_path,
    COALESCE(json_extract(body_json, '$.fields.createdAt.timestampValue'), updated_at, '') DESC,
    document_id DESC
  )
  WHERE collection = 'messages';

-- Support parent conversation membership lookups by indexed document path.
CREATE INDEX IF NOT EXISTS idx_app_conversations_root_id
  ON app_documents(document_id)
  WHERE collection = 'conversations' AND parent_path = '';

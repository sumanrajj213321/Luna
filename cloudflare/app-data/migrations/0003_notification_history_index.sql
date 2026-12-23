-- Speed up recipient-scoped D1 notification history pagination.
CREATE INDEX IF NOT EXISTS idx_app_notifications_recipient_created_id
  ON app_documents(
    json_extract(body_json, '$.fields.recipientId.stringValue'),
    COALESCE(json_extract(body_json, '$.fields.createdAt.timestampValue'), updated_at, '') DESC,
    document_id DESC
  )
  WHERE collection = 'notifications' AND parent_path = '';

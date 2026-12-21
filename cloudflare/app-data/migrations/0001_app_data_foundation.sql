-- Yuna app-data database foundation.
-- Separate from yuna-catalog: never mix mutable user data with catalogue rows.
-- Imported document bodies are stored as Firestore REST-format JSON to preserve
-- values exactly during the first migration pass. Application APIs must decode
-- and validate fields before exposing or mutating them.

PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS migration_batches (
  batch_id TEXT PRIMARY KEY,
  source_project TEXT NOT NULL,
  source_database TEXT NOT NULL DEFAULT '(default)',
  source_exported_at TEXT,
  status TEXT NOT NULL CHECK (status IN ('staged', 'validated', 'cutover', 'rolled_back')),
  document_count INTEGER NOT NULL DEFAULT 0,
  created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%fZ','now')),
  validated_at TEXT,
  notes TEXT
);

CREATE TABLE IF NOT EXISTS app_documents (
  collection TEXT NOT NULL,
  document_id TEXT NOT NULL,
  parent_path TEXT NOT NULL DEFAULT '',
  owner_uid TEXT,
  created_at TEXT,
  updated_at TEXT,
  body_json TEXT NOT NULL CHECK (json_valid(body_json)),
  source_update_time TEXT,
  migration_batch_id TEXT,
  PRIMARY KEY (collection, parent_path, document_id),
  FOREIGN KEY (migration_batch_id) REFERENCES migration_batches(batch_id)
);

CREATE INDEX IF NOT EXISTS idx_app_documents_owner
  ON app_documents(owner_uid, collection, updated_at DESC);

CREATE INDEX IF NOT EXISTS idx_app_documents_collection_updated
  ON app_documents(collection, updated_at DESC, document_id);

CREATE TABLE IF NOT EXISTS app_idempotency (
  actor_uid TEXT NOT NULL,
  operation TEXT NOT NULL,
  idempotency_key TEXT NOT NULL,
  response_json TEXT NOT NULL CHECK (json_valid(response_json)),
  created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%fZ','now')),
  PRIMARY KEY (actor_uid, operation, idempotency_key)
);

CREATE TABLE IF NOT EXISTS app_ledger (
  transaction_id TEXT PRIMARY KEY,
  actor_uid TEXT NOT NULL,
  transaction_type TEXT NOT NULL,
  amount_decimal TEXT NOT NULL CHECK (length(amount_decimal) > 0),
  currency TEXT NOT NULL DEFAULT 'coins',
  reference_type TEXT,
  reference_id TEXT,
  created_at TEXT NOT NULL,
  metadata_json TEXT NOT NULL DEFAULT '{}' CHECK (json_valid(metadata_json))
);

CREATE INDEX IF NOT EXISTS idx_app_ledger_actor_created
  ON app_ledger(actor_uid, created_at DESC, transaction_id);

-- Prevent accidental writes to the catalogue database by requiring a distinct
-- D1 binding named APP_DATA_DB in the future app-data Worker.

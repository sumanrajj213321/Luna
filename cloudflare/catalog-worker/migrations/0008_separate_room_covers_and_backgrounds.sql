-- Separate stage-cover artwork from the animated room-background catalogue.
-- Preserve all existing catalogue rows and their IDs.
CREATE TABLE catalog_items_next (
  id TEXT PRIMARY KEY NOT NULL,
  catalog_type TEXT NOT NULL CHECK (catalog_type IN ('gift','frame','title','badge','charm','room_cover','room_background','vip')),
  name TEXT NOT NULL,
  category TEXT NOT NULL DEFAULT '',
  price INTEGER NOT NULL DEFAULT 0 CHECK (price >= 0),
  sort_order INTEGER NOT NULL DEFAULT 0,
  active INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0,1)),
  payload TEXT NOT NULL DEFAULT '{}',
  updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO catalog_items_next
  (id,catalog_type,name,category,price,sort_order,active,payload,updated_at)
SELECT
  id,
  CASE WHEN catalog_type = 'room_background' THEN 'room_cover' ELSE catalog_type END,
  name,category,price,sort_order,active,payload,updated_at
FROM catalog_items;

DROP TABLE catalog_items;
ALTER TABLE catalog_items_next RENAME TO catalog_items;
CREATE INDEX idx_catalog_type_active_sort
  ON catalog_items(catalog_type, active, sort_order, id);

-- The actual animated room background currently packaged in the app.
INSERT OR REPLACE INTO catalog_items
  (id,catalog_type,name,category,price,sort_order,active,payload)
VALUES
  ('sakura','room_background','Sakura','Animated Room Background',0,1,1,'{"assetKey":"sakura"}');

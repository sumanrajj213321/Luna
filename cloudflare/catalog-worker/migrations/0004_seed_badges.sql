-- Add the badge shop category without losing existing catalogue rows.
CREATE TABLE catalog_items_next (
  id TEXT PRIMARY KEY NOT NULL,
  catalog_type TEXT NOT NULL CHECK (catalog_type IN ('gift','frame','title','badge','charm','room_background','vip')),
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
SELECT id,catalog_type,name,category,price,sort_order,active,payload,updated_at
FROM catalog_items;
DROP TABLE catalog_items;
ALTER TABLE catalog_items_next RENAME TO catalog_items;
CREATE INDEX idx_catalog_type_active_sort
  ON catalog_items(catalog_type, active, sort_order, id);

-- Seed the current in-app badge shop defaults. Safe to re-run.
INSERT OR REPLACE INTO catalog_items (id,catalog_type,name,category,price,sort_order,active,payload) VALUES
('lucky_star','badge','Lucky Star','Badge',0,0,1,'{"colorArgb":"0xFF34D399","description":"A free bright start"}'),
('top_fan','badge','Top Fan','Badge',5000,1,1,'{"colorArgb":"0xFFFFC857","description":"Show your support"}'),
('social_star','badge','Social Star','Badge',8000,2,1,'{"colorArgb":"0xFFFF6FAE","description":"A badge for social vibes"}'),
('explorer','badge','Explorer','Badge',12000,3,1,'{"colorArgb":"0xFF45B7F0","description":"Always discovering"}'),
('dreamer','badge','Dreamer','Badge',15000,4,1,'{"colorArgb":"0xFF9B7BFF","description":"Made of big dreams"}'),
('super_star','badge','Super Star','Badge',18000,5,1,'{"colorArgb":"0xFF36C9E8","description":"Shine on every profile"}'),
('friendship','badge','Friendship','Badge',20000,6,1,'{"colorArgb":"0xFFFF984F","description":"Celebrate good connections"}'),
('party_king','badge','Party King','Badge',22000,7,1,'{"colorArgb":"0xFFFF5D73","description":"Bring the room to life"}'),
('fashion_icon','badge','Fashion Icon','Badge',25000,8,1,'{"colorArgb":"0xFFC084FC","description":"Stand out in style"}'),
('royal','badge','Royal','Badge',28000,9,1,'{"colorArgb":"0xFFD4AF37","description":"A royal signature"}'),
('legend_badge','badge','Legend','Badge',30000,10,1,'{"colorArgb":"0xFFFFB347","description":"A lasting VibePlay mark"}'),
('vibeplay_star','badge','VibePlay Star','Badge',35000,11,1,'{"colorArgb":"0xFF8B7CFF","description":"The signature badge"}');

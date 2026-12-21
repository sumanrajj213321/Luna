-- Seed the existing Scarlet Moon room background asset in D1.
-- Keep Sakura from migration 0008 and preserve both existing app asset keys.
INSERT OR REPLACE INTO catalog_items
(id,catalog_type,name,category,price,sort_order,active,payload)
VALUES
('scarlet_moon','room_background','Scarlet Moon','Animated Room Background',0,0,1,'{"assetKey":"scarlet_moon"}');

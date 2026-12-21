-- Keep catalogue IDs unique across types. "star_voyager" is an existing
-- profile-title ID, so the room background must use a namespaced ID.
INSERT OR REPLACE INTO catalog_items
(id,catalog_type,name,category,price,sort_order,active,payload,unlock_level)
VALUES
('room_bg_star_voyager','room_background','Star Voyager','Animated Room Background',0,6,1,'{"assetKey":"star_voyager"}',6);

-- Restore the profile title that migration 0012 accidentally shadowed by ID.
INSERT OR REPLACE INTO catalog_items
(id,catalog_type,name,category,price,sort_order,active,payload)
VALUES
('star_voyager','title','Star Voyager','Profile title',1000,5,1,'{"colorArgb":"0xFFB8B8FF","subtitle":"3 days · Profile title"}');

-- Remove the colliding room-background row while preserving the title above.
DELETE FROM catalog_items WHERE id = 'star_voyager' AND catalog_type = 'room_background';

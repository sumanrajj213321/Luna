-- Align the room-background catalogue with Host Stage Controls:
-- Grey is always available, then one distinct background unlocks per level 1..15.
INSERT OR REPLACE INTO catalog_items
(id,catalog_type,name,category,price,sort_order,active,payload,unlock_level)
VALUES
('grey','room_background','Grey','Animated Room Background',0,0,1,'{"assetKey":"grey"}',1),
('ocean_sapphire','room_background','Ocean Sapphire','Animated Room Background',0,1,1,'{"assetKey":"ocean_sapphire"}',1),
('sakura','room_background','Sakura','Animated Room Background',0,2,1,'{"assetKey":"sakura"}',2),
('scarlet_moon','room_background','Scarlet Moon','Animated Room Background',0,3,1,'{"assetKey":"scarlet_moon"}',3),
('celestial_tides','room_background','Celestial Tides','Animated Room Background',0,4,1,'{"assetKey":"celestial_tides"}',4),
('royal_bloom','room_background','Royal Bloom','Animated Room Background',0,5,1,'{"assetKey":"royal_bloom"}',5),
('star_voyager','room_background','Star Voyager','Animated Room Background',0,6,1,'{"assetKey":"star_voyager"}',6),
('emerald_palace','room_background','Emerald Palace','Animated Room Background',0,7,1,'{"assetKey":"emerald_palace"}',7),
('golden_cascade','room_background','Golden Cascade','Animated Room Background',0,8,1,'{"assetKey":"golden_cascade"}',8),
('rose_velvet','room_background','Rose Velvet','Animated Room Background',0,9,1,'{"assetKey":"rose_velvet"}',9),
('aurora_luxe','room_background','Aurora Luxe','Animated Room Background',0,10,1,'{"assetKey":"aurora_luxe"}',10),
('cosmic_amethyst','room_background','Cosmic Amethyst','Animated Room Background',0,11,1,'{"assetKey":"cosmic_amethyst"}',11),
('royal_gold','room_background','Royal Gold','Animated Room Background',0,12,1,'{"assetKey":"royal_gold"}',12),
('obsidian_silver','room_background','Obsidian Silver','Animated Room Background',0,13,1,'{"assetKey":"obsidian_silver"}',13),
('crystal_circuit','room_background','Crystal Circuit','Animated Room Background',0,14,1,'{"assetKey":"crystal_circuit"}',14),
('cosmic_orbit','room_background','Cosmic Orbit','Animated Room Background',0,15,1,'{"assetKey":"cosmic_orbit"}',15);

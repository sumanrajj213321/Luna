-- Restore the 12 previously implemented animated room themes to D1.
-- Sakura and Scarlet Moon are seeded by migrations 0008 and 0009.
INSERT OR REPLACE INTO catalog_items
(id,catalog_type,name,category,price,sort_order,active,payload)
VALUES
('aurora_luxe','room_background','Aurora Luxe','Animated Room Background',0,13,'1','{"assetKey":"aurora_luxe"}'),
('royal_gold','room_background','Royal Gold','Animated Room Background',0,14,1,'{"assetKey":"royal_gold"}'),
('rose_velvet','room_background','Rose Velvet','Animated Room Background',0,3,1,'{"assetKey":"rose_velvet"}'),
('emerald_palace','room_background','Emerald Palace','Animated Room Background',0,4,1,'{"assetKey":"emerald_palace"}'),
('ocean_sapphire','room_background','Ocean Sapphire','Animated Room Background',0,5,1,'{"assetKey":"ocean_sapphire"}'),
('cosmic_amethyst','room_background','Cosmic Amethyst','Animated Room Background',0,6,1,'{"assetKey":"cosmic_amethyst"}'),
('obsidian_silver','room_background','Obsidian Silver','Animated Room Background',0,7,1,'{"assetKey":"obsidian_silver"}'),
('celestial_tides','room_background','Celestial Tides','Animated Room Background',0,8,1,'{"assetKey":"celestial_tides"}'),
('royal_bloom','room_background','Royal Bloom','Animated Room Background',0,9,1,'{"assetKey":"royal_bloom"}'),
('cosmic_orbit','room_background','Cosmic Orbit','Animated Room Background',0,10,1,'{"assetKey":"cosmic_orbit"}'),
('golden_cascade','room_background','Golden Cascade','Animated Room Background',0,11,1,'{"assetKey":"golden_cascade"}'),
('crystal_circuit','room_background','Crystal Circuit','Animated Room Background',0,12,1,'{"assetKey":"crystal_circuit"}');

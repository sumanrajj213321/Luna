-- Add room-level unlock metadata to catalogue entries.
ALTER TABLE catalog_items
ADD COLUMN unlock_level INTEGER NOT NULL DEFAULT 1 CHECK (unlock_level >= 1 AND unlock_level <= 20);

-- Backgrounds unlock progressively; all 14 are available by room level 14,
-- so a level-20 room can select every existing background.
UPDATE catalog_items SET unlock_level = CASE id
  WHEN 'sakura' THEN 1
  WHEN 'scarlet_moon' THEN 2
  WHEN 'aurora_luxe' THEN 3
  WHEN 'royal_gold' THEN 4
  WHEN 'rose_velvet' THEN 5
  WHEN 'emerald_palace' THEN 6
  WHEN 'ocean_sapphire' THEN 7
  WHEN 'cosmic_amethyst' THEN 8
  WHEN 'obsidian_silver' THEN 9
  WHEN 'celestial_tides' THEN 10
  WHEN 'royal_bloom' THEN 11
  WHEN 'cosmic_orbit' THEN 12
  WHEN 'golden_cascade' THEN 13
  WHEN 'crystal_circuit' THEN 14
  ELSE unlock_level
END
WHERE catalog_type = 'room_background';

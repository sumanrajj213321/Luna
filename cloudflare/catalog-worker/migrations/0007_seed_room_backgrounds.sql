-- Room stage cover catalogue. These four keys map to artwork already packaged in the Android app.
INSERT INTO catalog_items (id, catalog_type, name, category, price, sort_order, active, payload)
VALUES
  ('party_stage', 'room_background', 'Neon Aurora Stage', 'Stage Cover', 0, 1, 1, '{"drawableKey":"party_stage"}'),
  ('chill_lounge', 'room_background', 'Lo-Fi Sunset Lounge', 'Stage Cover', 0, 2, 1, '{"drawableKey":"chill_lounge"}'),
  ('music_arena', 'room_background', 'Concert Equalizer', 'Stage Cover', 0, 3, 1, '{"drawableKey":"music_arena"}'),
  ('vip_crown', 'room_background', 'Royal VIP Lounge', 'Stage Cover', 0, 4, 1, '{"drawableKey":"vip_crown"}')
ON CONFLICT(id) DO UPDATE SET
  catalog_type = excluded.catalog_type,
  name = excluded.name,
  category = excluded.category,
  price = excluded.price,
  sort_order = excluded.sort_order,
  active = excluded.active,
  payload = excluded.payload,
  updated_at = CURRENT_TIMESTAMP;

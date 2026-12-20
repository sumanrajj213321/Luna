-- The badge catalogue entries were not approved by the app owner.
-- Keep historical rows for migration safety, but prevent them from being returned.
UPDATE catalog_items SET active = 0, updated_at = CURRENT_TIMESTAMP WHERE catalog_type = 'badge';

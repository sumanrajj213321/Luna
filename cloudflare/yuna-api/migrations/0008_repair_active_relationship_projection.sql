-- Repair active relationship projections from the D1 write model.
-- Keep both directional links so each user's profile query can use
-- relationship_links as its canonical source.
INSERT OR IGNORE INTO relationship_links
  (user_id, partner_id, tag_type, ring_id, started_at, updated_at)
SELECT user_a, user_b, COALESCE(NULLIF(active_tag_type, ''), accepted_tag_type),
       CASE WHEN COALESCE(NULLIF(active_tag_type, ''), accepted_tag_type) = 'COUPLE' THEN ring_id ELSE NULL END,
       updated_at, updated_at
FROM relationship_pairs
WHERE tag_status = 'ACTIVE'
  AND COALESCE(NULLIF(active_tag_type, ''), accepted_tag_type) IN ('COUPLE','BRO','BESTIE','CONFIDANT')
  AND user_a <> user_b;

INSERT OR IGNORE INTO relationship_links
  (user_id, partner_id, tag_type, ring_id, started_at, updated_at)
SELECT user_b, user_a, COALESCE(NULLIF(active_tag_type, ''), accepted_tag_type),
       CASE WHEN COALESCE(NULLIF(active_tag_type, ''), accepted_tag_type) = 'COUPLE' THEN ring_id ELSE NULL END,
       updated_at, updated_at
FROM relationship_pairs
WHERE tag_status = 'ACTIVE'
  AND COALESCE(NULLIF(active_tag_type, ''), accepted_tag_type) IN ('COUPLE','BRO','BESTIE','CONFIDANT')
  AND user_a <> user_b;

INSERT OR IGNORE INTO relationship_public_tags
  (tag_id, user_a, user_b, tag_type, status, intimacy_points, started_at, updated_at)
SELECT pair_id, user_a, user_b,
       COALESCE(NULLIF(active_tag_type, ''), accepted_tag_type),
       'ACTIVE', familiarity_points, updated_at, updated_at
FROM relationship_pairs
WHERE tag_status = 'ACTIVE'
  AND COALESCE(NULLIF(active_tag_type, ''), accepted_tag_type) IN ('COUPLE','BRO','BESTIE','CONFIDANT')
  AND user_a <> user_b;

-- V5: Fill missing image URLs for seeded artisan, news articles, and production logs

UPDATE artisan_profiles
SET images = '["https://images.unsplash.com/photo-1610701596007-11502861dcfa?auto=format&fit=crop&w=800&q=80"]'::jsonb
WHERE id = '10000000-0000-0000-0000-000000000001'
  AND (images IS NULL OR images = '[]'::jsonb);

UPDATE news
SET images = '["https://images.unsplash.com/photo-1544787219-7f47ccb76574?w=800&q=80"]'::jsonb
WHERE id = '90000000-0000-0000-0000-000000000001'
  AND (images IS NULL OR images = '[]'::jsonb);

UPDATE news
SET images = '["https://images.unsplash.com/photo-1493106641515-6b5631de4bb9?w=800&q=80"]'::jsonb
WHERE id = '90000000-0000-0000-0000-000000000002'
  AND (images IS NULL OR images = '[]'::jsonb);

UPDATE news
SET images = '["https://images.unsplash.com/photo-1578500494198-246f612d3b3d?w=800&q=80"]'::jsonb
WHERE id = '90000000-0000-0000-0000-000000000003'
  AND (images IS NULL OR images = '[]'::jsonb);

UPDATE production_logs
SET images = '["https://images.unsplash.com/photo-1565193566173-7a0ee3dbe261?w=800&q=80"]'::jsonb
WHERE id IN ('40000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000002')
  AND (images IS NULL OR images = '[]'::jsonb);

UPDATE production_logs
SET images = '["https://images.unsplash.com/photo-1578749556568-bc2c40e68b61?w=800&q=80"]'::jsonb
WHERE id IN ('40000000-0000-0000-0000-000000000003', '40000000-0000-0000-0000-000000000005')
  AND (images IS NULL OR images = '[]'::jsonb);

UPDATE production_logs
SET images = '["https://upload.wikimedia.org/wikipedia/commons/4/41/Wood-fired-kilns.jpg"]'::jsonb
WHERE id = '40000000-0000-0000-0000-000000000004'
  AND (images IS NULL OR images = '[]'::jsonb);

UPDATE production_logs
SET images = '["https://images.unsplash.com/photo-1610701596007-11502861dcfa?w=800&q=80"]'::jsonb
WHERE id IN ('40000000-0000-0000-0000-000000000006', '40000000-0000-0000-0000-000000000007')
  AND (images IS NULL OR images = '[]'::jsonb);

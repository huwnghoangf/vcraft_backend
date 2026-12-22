-- V6: Add shared demo image to all artisan profiles

UPDATE artisan_profiles
SET images = '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=1200"]'::jsonb,
    certificates = '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=1200"]'::jsonb,
    updated_at = CURRENT_TIMESTAMP
WHERE images IS NULL OR images = '[]'::jsonb;

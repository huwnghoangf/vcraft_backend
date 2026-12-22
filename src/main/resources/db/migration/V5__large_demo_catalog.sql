-- V5: Large demo dataset for pagination and filtering

INSERT INTO users (id, email, password_hash, full_name, phone, role, status)
SELECT
    ('00000000-0000-0000-0000-' || LPAD((i + 5)::text, 12, '0'))::uuid,
    'artisan' || (i + 3) || '@vcraft.vn',
    '$2a$10$jqmc./tQysLyXTNGg8M4CeIlAO5GffLskOQWPRLjPYfLidU3fVWEO',
    'Nghệ nhân Demo ' || (i + 3),
    '0912' || LPAD((i + 3)::text, 6, '0'),
    'ARTISAN', 'ACTIVE'
FROM generate_series(1, 7) AS i
ON CONFLICT (id) DO NOTHING;

INSERT INTO artisan_profiles (id, user_id, workshop_name, owner_name, phone, address, district,
                              latitude, longitude, open_status, description, family_history, status)
SELECT
    ('10000000-0000-0000-0000-' || LPAD((i + 3)::text, 12, '0'))::uuid,
    ('00000000-0000-0000-0000-' || LPAD((i + 5)::text, 12, '0'))::uuid,
    'Xưởng Gốm Demo ' || (i + 3),
    'Nghệ nhân Demo ' || (i + 3),
    '0912' || LPAD((i + 3)::text, 6, '0'),
    'Làng nghề Bát Tràng, Gia Lâm, Hà Nội',
    CASE WHEN i % 2 = 0 THEN 'Bát Tràng' ELSE 'Giang Cao' END,
    20.9750 + (i * 0.0007), 105.9080 + (i * 0.0007), true,
    'Xưởng gốm mẫu phục vụ trình diễn dữ liệu vCraft.',
    'Dữ liệu demo xưởng gốm truyền thống.', 'APPROVED'
FROM generate_series(1, 7) AS i
ON CONFLICT (id) DO NOTHING;

INSERT INTO products (id, artisan_id, category_id, name, description, price, stock, images)
SELECT
    ('30000000-0000-0000-0000-' || LPAD(n::text, 12, '0'))::uuid,
    (ARRAY[
        '10000000-0000-0000-0000-000000000001'::uuid,
        '10000000-0000-0000-0000-000000000002'::uuid,
        '10000000-0000-0000-0000-000000000003'::uuid,
        '10000000-0000-0000-0000-000000000004'::uuid,
        '10000000-0000-0000-0000-000000000005'::uuid,
        '10000000-0000-0000-0000-000000000006'::uuid,
        '10000000-0000-0000-0000-000000000007'::uuid,
        '10000000-0000-0000-0000-000000000008'::uuid,
        '10000000-0000-0000-0000-000000000009'::uuid,
        '10000000-0000-0000-0000-000000000010'::uuid
    ])[((n - 1) % 10) + 1],
    ('20000000-0000-0000-0000-00000000000' || ((n % 5) + 1))::uuid,
    CASE ((n % 5) + 1)
        WHEN 1 THEN 'Bộ ấm chén Bát Tràng phiên bản ' || n
        WHEN 2 THEN 'Bình hoa thủ công phiên bản ' || n
        WHEN 3 THEN 'Đồ thờ men rạn phiên bản ' || n
        WHEN 4 THEN 'Bộ bát đĩa gia dụng phiên bản ' || n
        ELSE 'Đồ mỹ nghệ gốm phiên bản ' || n
    END,
    'Sản phẩm demo được tạo tự động để kiểm thử danh mục và phân trang.',
    150000 + ((n * 37500) % 2500000),
    5 + (n % 96),
    '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=800"]'::jsonb
FROM generate_series(31, 330) AS n
ON CONFLICT (id) DO NOTHING;

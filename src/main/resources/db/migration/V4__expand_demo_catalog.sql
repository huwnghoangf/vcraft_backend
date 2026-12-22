-- V4: Mở rộng dữ liệu demo: thêm xưởng và sản phẩm cho phân trang

INSERT INTO users (id, email, password_hash, full_name, phone, role, status)
VALUES
('00000000-0000-0000-0000-000000000004', 'artisan2@vcraft.vn', '$2a$10$jqmc./tQysLyXTNGg8M4CeIlAO5GffLskOQWPRLjPYfLidU3fVWEO', 'Nghệ nhân Trần Minh Hùng', '0911222333', 'ARTISAN', 'ACTIVE'),
('00000000-0000-0000-0000-000000000005', 'artisan3@vcraft.vn', '$2a$10$jqmc./tQysLyXTNGg8M4CeIlAO5GffLskOQWPRLjPYfLidU3fVWEO', 'Nghệ nhân Lê Thu Hà', '0911444555', 'ARTISAN', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO artisan_profiles (id, user_id, workshop_name, owner_name, phone, address, district, latitude, longitude, open_status, description, family_history, status)
VALUES
('10000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000004', 'Xưởng Gốm Men Ngọc Gia Lâm', 'Trần Minh Hùng', '0911222333', 'Thôn Bát Tràng, Gia Lâm, Hà Nội', 'Bát Tràng', 20.9791, 105.9131, true, 'Chuyên các sản phẩm men ngọc và men hỏa biến.', 'Ba đời làm gốm gia truyền.', 'APPROVED'),
('10000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000005', 'Gốm Thủ Công Thu Hà', 'Lê Thu Hà', '0911444555', 'Thôn Giang Cao, Gia Lâm, Hà Nội', 'Giang Cao', 20.9768, 105.9098, true, 'Xưởng gốm thủ công trang trí và đồ gia dụng.', 'Gìn giữ kỹ thuật vẽ tay truyền thống.', 'APPROVED')
ON CONFLICT (id) DO NOTHING;

INSERT INTO products (id, artisan_id, category_id, name, description, price, stock, images)
SELECT
    ('30000000-0000-0000-0000-' || LPAD(n::text, 12, '0'))::uuid,
    CASE WHEN n % 2 = 0 THEN '10000000-0000-0000-0000-000000000002'::uuid
         ELSE '10000000-0000-0000-0000-000000000003'::uuid END,
    ('20000000-0000-0000-0000-00000000000' || ((n % 5) + 1))::uuid,
    CASE ((n % 5) + 1)
        WHEN 1 THEN 'Bộ ấm chén thủ công mẫu ' || n
        WHEN 2 THEN 'Bình hoa gốm nghệ thuật mẫu ' || n
        WHEN 3 THEN 'Đồ thờ men rạn mẫu ' || n
        WHEN 4 THEN 'Bộ bát đĩa gia dụng mẫu ' || n
        ELSE 'Đồ mỹ nghệ gốm mẫu ' || n
    END,
    'Sản phẩm gốm thủ công Bát Tràng phục vụ dữ liệu demo.',
    180000 + (n * 47500),
    5 + (n % 26),
    '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=800"]'::jsonb
FROM generate_series(11, 30) AS n
ON CONFLICT (id) DO NOTHING;

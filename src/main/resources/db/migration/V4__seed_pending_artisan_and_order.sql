-- V4: Seed 1 pending artisan (for Admin approval demo) and 1 sample order (for Buyer/Artisan order tracking)
-- Mật khẩu mặc định cho tài khoản mẫu: uet123456

-- 1. Nghệ nhân đang chờ duyệt (PENDING) để test luồng kiểm duyệt của Admin
INSERT INTO users (id, email, password_hash, full_name, phone, role, status)
VALUES (
    '00000000-0000-0000-0000-000000000006',
    'artisan_pending@vcraft.vn',
    '$2a$10$jqmc./tQysLyXTNGg8M4CeIlAO5GffLskOQWPRLjPYfLidU3fVWEO',
    'Nghệ nhân Vũ Minh Khang',
    '0915678901',
    'ARTISAN',
    'ACTIVE'
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO artisan_profiles (
    id, user_id, workshop_name, owner_name, phone, address, district,
    latitude, longitude, open_status, description, family_history, images, status
) VALUES (
    '10000000-0000-0000-0000-000000000004',
    '00000000-0000-0000-0000-000000000006',
    'Xưởng Gốm Minh Khang (Chờ duyệt)',
    'Vũ Minh Khang',
    '0915678901',
    'Ngõ 3, Thôn 1, Xã Bát Tràng, Gia Lâm, Hà Nội',
    'Bát Tràng',
    20.9754,
    105.9138,
    false,
    'Xưởng chuyên chế tác tượng gốm trang trí và bình hoa men tro cổ truyền.',
    'Hộ gia đình mới tách xưởng từ gia tộc làm gốm 3 đời tại Thôn 1 Bát Tràng.',
    '["https://images.unsplash.com/photo-1581783898377-1c85bf937427?auto=format&fit=crop&w=800&q=80"]'::jsonb,
    'PENDING'
)
ON CONFLICT (id) DO NOTHING;

-- 2. Đơn hàng mẫu của Buyer để test theo dõi/cập nhật trạng thái đơn hàng
INSERT INTO orders (id, buyer_id, shipping_address, payment_method, note, status, total_amount)
VALUES (
    'a0000000-0000-0000-0000-000000000001',
    '00000000-0000-0000-0000-000000000003',
    '144 Xuân Thủy, Cầu Giấy, Hà Nội',
    'COD',
    'Giao giờ hành chính, đóng gói chống sốc cẩn thận.',
    'PENDING',
    2230000.00
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO order_items (id, order_id, product_id, artisan_id, product_name, price, quantity)
VALUES
    (
        'b0000000-0000-0000-0000-000000000001',
        'a0000000-0000-0000-0000-000000000001',
        '50000000-0000-0000-0000-000000000001',
        '10000000-0000-0000-0000-000000000001',
        'Bộ Ấm Chén Men Lam Vẽ Sen Cổ',
        1250000.00,
        1
    ),
    (
        'b0000000-0000-0000-0000-000000000002',
        'a0000000-0000-0000-0000-000000000001',
        '50000000-0000-0000-0000-000000000002',
        '10000000-0000-0000-0000-000000000001',
        'Ấm Tích Men Rạn Bọc Đồng Cổ Truyền',
        980000.00,
        1
    )
ON CONFLICT (id) DO NOTHING;

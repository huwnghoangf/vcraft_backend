-- V3: Seed sample products for the approved artisan
-- Dùng chung một ảnh mẫu để thuận tiện cho môi trường demo.

INSERT INTO products (
    id, artisan_id, category_id, name, description, price, stock, images
) VALUES
(
    '30000000-0000-0000-0000-000000000001',
    '10000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    'Bộ ấm chén men lam Bát Tràng',
    'Bộ ấm chén thủ công men lam truyền thống, phù hợp dùng trà hằng ngày.',
    450000, 25,
    '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=800"]'::jsonb
),
(
    '30000000-0000-0000-0000-000000000002',
    '10000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    'Ấm trà men rạn cổ',
    'Ấm trà vuốt tay với lớp men rạn mang vẻ đẹp cổ điển của gốm Bát Tràng.',
    680000, 12,
    '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=800"]'::jsonb
),
(
    '30000000-0000-0000-0000-000000000003',
    '10000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000002',
    'Bình hoa men ngọc thủ công',
    'Bình hoa dáng thanh lịch, hoàn thiện bằng men ngọc xanh dịu.',
    520000, 18,
    '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=800"]'::jsonb
),
(
    '30000000-0000-0000-0000-000000000004',
    '10000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000002',
    'Lọ lộc bình men rạn đắp nổi',
    'Lọ lộc bình trang trí với họa tiết đắp nổi thủ công.',
    1250000, 8,
    '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=800"]'::jsonb
),
(
    '30000000-0000-0000-0000-000000000005',
    '10000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000003',
    'Bát hương men rạn cổ',
    'Bát hương gốm thủ công, men rạn cổ truyền thống.',
    390000, 15,
    '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=800"]'::jsonb
),
(
    '30000000-0000-0000-0000-000000000006',
    '10000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000003',
    'Mâm bồng men lam',
    'Mâm bồng trang trí hoa văn truyền thống, nung ở nhiệt độ cao.',
    350000, 20,
    '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=800"]'::jsonb
),
(
    '30000000-0000-0000-0000-000000000007',
    '10000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000004',
    'Bộ bát đĩa gia dụng men kem',
    'Bộ bát đĩa thủ công với màu men tự nhiên, an toàn cho sử dụng hằng ngày.',
    780000, 10,
    '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=800"]'::jsonb
),
(
    '30000000-0000-0000-0000-000000000008',
    '10000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000004',
    'Đĩa trang trí họa tiết sen',
    'Đĩa gốm vẽ tay họa tiết hoa sen theo phong cách Bát Tràng.',
    240000, 30,
    '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=800"]'::jsonb
),
(
    '30000000-0000-0000-0000-000000000009',
    '10000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000005',
    'Tranh gốm phù điêu đồng quê',
    'Tranh gốm ghép mảnh lấy cảm hứng từ cảnh làng quê Bắc Bộ.',
    950000, 6,
    '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=800"]'::jsonb
),
(
    '30000000-0000-0000-0000-000000000010',
    '10000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000005',
    'Tượng gốm nghệ thuật dáng thiền',
    'Tượng gốm tạo hình thủ công, thích hợp trang trí không gian sống.',
    620000, 9,
    '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=800"]'::jsonb
)
ON CONFLICT (id) DO NOTHING;

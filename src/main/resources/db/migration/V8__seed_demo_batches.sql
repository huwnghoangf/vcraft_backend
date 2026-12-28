-- V8: Seed demo production batches, production logs, and product relations

INSERT INTO batches (id, artisan_id, name, description, quantity, status, qr_token)
VALUES
(
    '40000000-0000-0000-0000-000000000001',
    '10000000-0000-0000-0000-000000000001',
    'Mẻ ấm chén men lam tháng 12',
    'Lô ấm chén men lam truyền thống của Xưởng Gốm Bát Tràng Cổ.',
    50, 'COMPLETED', 'demo-batch-0001'
),
(
    '40000000-0000-0000-0000-000000000002',
    '10000000-0000-0000-0000-000000000001',
    'Mẻ bình hoa men ngọc',
    'Lô bình hoa men ngọc thủ công.',
    30, 'IN_PROGRESS', 'demo-batch-0002'
),
(
    '40000000-0000-0000-0000-000000000003',
    '10000000-0000-0000-0000-000000000002',
    'Mẻ gốm men ngọc Gia Lâm',
    'Lô sản phẩm demo của Xưởng Gốm Men Ngọc Gia Lâm.',
    40, 'COMPLETED', 'demo-batch-0003'
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO production_logs (id, batch_id, stage, note, logged_at)
VALUES
('41000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000001', 'Nhào đất', 'Đất cao lanh được lọc và nhào kỹ.', CURRENT_TIMESTAMP - INTERVAL '5 days'),
('41000000-0000-0000-0000-000000000002', '40000000-0000-0000-0000-000000000001', 'Vuốt', 'Tạo hình thủ công trên bàn xoay.', CURRENT_TIMESTAMP - INTERVAL '4 days'),
('41000000-0000-0000-0000-000000000003', '40000000-0000-0000-0000-000000000001', 'Trang trí', 'Vẽ họa tiết sen bằng màu cobalt.', CURRENT_TIMESTAMP - INTERVAL '3 days'),
('41000000-0000-0000-0000-000000000004', '40000000-0000-0000-0000-000000000001', 'Nung', 'Nung sản phẩm ở nhiệt độ tiêu chuẩn.', CURRENT_TIMESTAMP - INTERVAL '2 days'),
('41000000-0000-0000-0000-000000000005', '40000000-0000-0000-0000-000000000001', 'Thành phẩm', 'Kiểm tra chất lượng và đóng gói.', CURRENT_TIMESTAMP - INTERVAL '1 day'),
('41000000-0000-0000-0000-000000000006', '40000000-0000-0000-0000-000000000002', 'Nhào đất', 'Chuẩn bị đất cho mẻ bình hoa.', CURRENT_TIMESTAMP - INTERVAL '2 days'),
('41000000-0000-0000-0000-000000000007', '40000000-0000-0000-0000-000000000002', 'Vuốt', 'Đang tạo hình bình hoa.', CURRENT_TIMESTAMP - INTERVAL '1 day'),
('41000000-0000-0000-0000-000000000008', '40000000-0000-0000-0000-000000000003', 'Thành phẩm', 'Lô sản phẩm đã hoàn thiện.', CURRENT_TIMESTAMP - INTERVAL '1 day')
ON CONFLICT (id) DO NOTHING;

UPDATE products
SET batch_id = '40000000-0000-0000-0000-000000000001'
WHERE id IN (
    '30000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000002'
);

UPDATE products
SET batch_id = '40000000-0000-0000-0000-000000000002'
WHERE id IN (
    '30000000-0000-0000-0000-000000000003',
    '30000000-0000-0000-0000-000000000004'
);

UPDATE products
SET batch_id = '40000000-0000-0000-0000-000000000003'
WHERE id IN (
    SELECT id FROM products
    WHERE artisan_id = '10000000-0000-0000-0000-000000000002'
    ORDER BY id
    LIMIT 2
);

-- V3: Seed sample data for products, artisans, batches, production logs, quotes, bids, reviews, and news
-- Mật khẩu mặc định cho các tài khoản mẫu: uet123456

-- 1. Thêm 2 nghệ nhân mẫu (đã APPROVED) để bản đồ và danh sách xưởng phong phú hơn
INSERT INTO users (id, email, password_hash, full_name, phone, role, status)
VALUES
    ('00000000-0000-0000-0000-000000000004', 'artisan2@vcraft.vn', '$2a$10$jqmc./tQysLyXTNGg8M4CeIlAO5GffLskOQWPRLjPYfLidU3fVWEO', 'Nghệ nhân Lê Minh Tâm', '0913456789', 'ARTISAN', 'ACTIVE'),
    ('00000000-0000-0000-0000-000000000005', 'artisan3@vcraft.vn', '$2a$10$jqmc./tQysLyXTNGg8M4CeIlAO5GffLskOQWPRLjPYfLidU3fVWEO', 'Nghệ nhân Phạm Trường Phát', '0914567890', 'ARTISAN', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO artisan_profiles (
    id, user_id, workshop_name, owner_name, phone, address, district,
    latitude, longitude, open_status, description, family_history, images, status
) VALUES
    (
        '10000000-0000-0000-0000-000000000002',
        '00000000-0000-0000-0000-000000000004',
        'Xưởng Gốm Sứ Tâm An Bát Tràng',
        'Lê Minh Tâm',
        '0913456789',
        'Thôn 2, Xã Bát Tràng, Gia Lâm, Hà Nội',
        'Bát Tràng',
        20.9768,
        105.9156,
        true,
        'Chuyên sản xuất bình hoa men ngọc, lộc bình phong thủy và đồ thờ men rạn đắp nổi.',
        'Hơn 40 năm kinh nghiệm chế tác gốm tâm linh và mỹ nghệ cao cấp.',
        '["https://images.unsplash.com/photo-1578749556568-bc2c40e68b61?auto=format&fit=crop&w=800&q=80"]'::jsonb,
        'APPROVED'
    ),
    (
        '10000000-0000-0000-0000-000000000003',
        '00000000-0000-0000-0000-000000000005',
        'Lò Gốm Trường Phát',
        'Phạm Trường Phát',
        '0914567890',
        'Xóm 5, Thôn Giang Cao, Bát Tràng, Gia Lâm, Hà Nội',
        'Bát Tràng',
        20.9802,
        105.9104,
        true,
        'Chuyên cung cấp bát đĩa gốm gia dụng nhà hàng, khách sạn và tranh gốm ghép mảnh nghệ thuật.',
        'Gia đình 3 đời làm nghề gốm gia dụng xuất khẩu sang Nhật Bản và châu Âu.',
        '["https://images.unsplash.com/photo-1565193566173-7a0ee3dbe261?auto=format&fit=crop&w=800&q=80"]'::jsonb,
        'APPROVED'
    )
ON CONFLICT (id) DO NOTHING;

-- 2. Lô sản xuất (Batches)
INSERT INTO batches (id, artisan_id, name, description, quantity, status, qr_code_url, qr_token)
VALUES
    (
        '30000000-0000-0000-0000-000000000001',
        '10000000-0000-0000-0000-000000000001',
        'Lô Ấm Chén Men Lam Cổ #BT-2026-01',
        'Lô ấm chén trà men lam vẽ tay họa tiết liên hoa, nung củi 1300°C.',
        50,
        'COMPLETED',
        '/api/v1/qr/VCRAFT-BT-2026-001',
        'VCRAFT-BT-2026-001'
    ),
    (
        '30000000-0000-0000-0000-000000000002',
        '10000000-0000-0000-0000-000000000002',
        'Lô Lộc Bình Men Rạn Đắp Nổi #BT-2026-02',
        'Lô lộc bình Tứ Quý 1m4 men rạn cổ đắp nổi thủ công.',
        12,
        'COMPLETED',
        '/api/v1/qr/VCRAFT-BT-2026-002',
        'VCRAFT-BT-2026-002'
    ),
    (
        '30000000-0000-0000-0000-000000000003',
        '10000000-0000-0000-0000-000000000003',
        'Lô Bát Đĩa Men Ngọc Gia Dụng #BT-2026-03',
        'Lô bát đĩa gốm men ngọc khử chì phục vụ nhà hàng cao cấp.',
        120,
        'IN_PROGRESS',
        '/api/v1/qr/VCRAFT-BT-2026-003',
        'VCRAFT-BT-2026-003'
    )
ON CONFLICT (id) DO NOTHING;

-- 3. Nhật ký sản xuất (Production Logs)
INSERT INTO production_logs (id, batch_id, stage, note, images, logged_at)
VALUES
    ('40000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', 'Nhào đất & Lọc cao lanh', 'Tuyển chọn đất sét trắng Trúc Thôn, lọc tạp chất qua rây 120 lỗ.', '[]'::jsonb, CURRENT_TIMESTAMP - INTERVAL '14 days'),
    ('40000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000001', 'Vuốt tay tạo hình', 'Nghệ nhân vuốt tay từng dáng ấm tích, phơi se trong bóng râm 48 giờ.', '[]'::jsonb, CURRENT_TIMESTAMP - INTERVAL '11 days'),
    ('40000000-0000-0000-0000-000000000003', '30000000-0000-0000-0000-000000000001', 'Vẽ hoa văn men lam', 'Vẽ tay họa tiết sen cổ bằng bút lông và oxit coban tự nhiên.', '[]'::jsonb, CURRENT_TIMESTAMP - INTERVAL '8 days'),
    ('40000000-0000-0000-0000-000000000004', '30000000-0000-0000-0000-000000000001', 'Nung lò 1300°C', 'Nung liên tục 36 giờ đạt nhiệt độ đỉnh 1300°C giúp men bóng và khử hoàn toàn tạp chất.', '[]'::jsonb, CURRENT_TIMESTAMP - INTERVAL '4 days'),
    ('40000000-0000-0000-0000-000000000005', '30000000-0000-0000-0000-000000000001', 'Kiểm định & Đóng gói', 'Kiểm tra âm thanh, độ khít nắp ấm và dán tem QR truy xuất nguồn gốc.', '[]'::jsonb, CURRENT_TIMESTAMP - INTERVAL '2 days'),
    ('40000000-0000-0000-0000-000000000006', '30000000-0000-0000-0000-000000000003', 'Nhào đất & Tạo khuôn', 'Chuẩn bị phôi đất sét trắng cho 120 bộ bát đĩa men ngọc.', '[]'::jsonb, CURRENT_TIMESTAMP - INTERVAL '3 days'),
    ('40000000-0000-0000-0000-000000000007', '30000000-0000-0000-0000-000000000003', 'Tráng men ngọc', 'Phủ men ngọc lục bảo 2 lớp chuẩn bị đưa vào lò nung gas.', '[]'::jsonb, CURRENT_TIMESTAMP - INTERVAL '1 day')
ON CONFLICT (id) DO NOTHING;

-- 4. Sản phẩm mẫu (8 sản phẩm thuộc 5 danh mục)
INSERT INTO products (id, artisan_id, category_id, batch_id, name, description, price, stock, images)
VALUES
    (
        '50000000-0000-0000-0000-000000000001',
        '10000000-0000-0000-0000-000000000001',
        '20000000-0000-0000-0000-000000000001',
        '30000000-0000-0000-0000-000000000001',
        'Bộ Ấm Chén Men Lam Vẽ Sen Cổ',
        'Bộ ấm chén 1 ấm 6 chén 7 đĩa kê men lam vẽ tay thủ công, giữ nhiệt tốt và tôn hương trà.',
        1250000.00,
        24,
        '["https://images.unsplash.com/photo-1578749556568-bc2c40e68b61?auto=format&fit=crop&w=800&q=80"]'::jsonb
    ),
    (
        '50000000-0000-0000-0000-000000000002',
        '10000000-0000-0000-0000-000000000001',
        '20000000-0000-0000-0000-000000000001',
        '30000000-0000-0000-0000-000000000001',
        'Ấm Tích Men Rạn Bọc Đồng Cổ Truyền',
        'Ấm tích dung tích 800ml men rạn giả cổ kết hợp quai đồng thủ công tinh xảo.',
        980000.00,
        15,
        '["https://images.unsplash.com/photo-1610701596007-11502861dcfa?auto=format&fit=crop&w=800&q=80"]'::jsonb
    ),
    (
        '50000000-0000-0000-0000-000000000003',
        '10000000-0000-0000-0000-000000000002',
        '20000000-0000-0000-0000-000000000002',
        '30000000-0000-0000-0000-000000000002',
        'Cặp Lộc Bình Tứ Quý Men Rạn Đắp Nổi 1m4',
        'Cặp lộc bình phong thủy Tùng - Cúc - Trúc - Mai đắp nổi thủ công hoàn toàn, men rạn cổ.',
        12500000.00,
        4,
        '["https://images.unsplash.com/photo-1565193566173-7a0ee3dbe261?auto=format&fit=crop&w=800&q=80"]'::jsonb
    ),
    (
        '50000000-0000-0000-0000-000000000004',
        '10000000-0000-0000-0000-000000000002',
        '20000000-0000-0000-0000-000000000002',
        NULL,
        'Bình Hoa Dáng Tỳ Bà Men Ngọc Lục Bảo',
        'Bình cắm hoa dáng tỳ bà cao 38cm, phủ men ngọc sáng bóng sang trọng cho phòng khách.',
        650000.00,
        30,
        '["https://images.unsplash.com/photo-1581783898377-1c85bf937427?auto=format&fit=crop&w=800&q=80"]'::jsonb
    ),
    (
        '50000000-0000-0000-0000-000000000005',
        '10000000-0000-0000-0000-000000000002',
        '20000000-0000-0000-0000-000000000003',
        NULL,
        'Bộ Đồ Thờ Men Rạn Đắp Nổi Rồng Chầu 11 Món',
        'Bộ đồ thờ Bát Tràng đầy đủ bát hương, mâm bồng, kỷ chén, lọ hoa men rạn đắp nổi vẽ vàng.',
        4800000.00,
        8,
        '["https://images.unsplash.com/photo-1578749556568-bc2c40e68b61?auto=format&fit=crop&w=800&q=80"]'::jsonb
    ),
    (
        '50000000-0000-0000-0000-000000000006',
        '10000000-0000-0000-0000-000000000003',
        '20000000-0000-0000-0000-000000000004',
        '30000000-0000-0000-0000-000000000003',
        'Bộ Bát Đĩa Men Hỏa Biến 10 Món',
        'Bộ bát đĩa gốm nung 1300°C khử chì hoàn toàn, an toàn cho máy rửa bát và lò vi sóng.',
        790000.00,
        45,
        '["https://images.unsplash.com/photo-1610701596007-11502861dcfa?auto=format&fit=crop&w=800&q=80"]'::jsonb
    ),
    (
        '50000000-0000-0000-0000-000000000007',
        '10000000-0000-0000-0000-000000000003',
        '20000000-0000-0000-0000-000000000004',
        NULL,
        'Set 6 Chén Cơm Gốm Men Kem Vẽ Chuồn Chuồn',
        'Chén cơm vẽ tay họa tiết chuồn chuồn tre Việt Nam, chất gốm dày dặn bền màu.',
        380000.00,
        60,
        '["https://images.unsplash.com/photo-1565193566173-7a0ee3dbe261?auto=format&fit=crop&w=800&q=80"]'::jsonb
    ),
    (
        '50000000-0000-0000-0000-000000000008',
        '10000000-0000-0000-0000-000000000003',
        '20000000-0000-0000-0000-000000000005',
        NULL,
        'Tranh Gốm Phù Điêu Vinh Quy Bái Tổ 1m2 x 60cm',
        'Tranh gốm đắp nổi thủ công khung gỗ sồi tự nhiên, thích hợp làm quà tặng tân gia.',
        3400000.00,
        6,
        '["https://images.unsplash.com/photo-1581783898377-1c85bf937427?auto=format&fit=crop&w=800&q=80"]'::jsonb
    )
ON CONFLICT (id) DO NOTHING;

-- 5. Yêu cầu báo giá sỉ (Quote Requests) & Chào giá (Bids)
INSERT INTO quote_requests (id, buyer_id, category_id, title, description, quantity, unit, deadline, status, target_artisan_ids)
VALUES
    (
        '60000000-0000-0000-0000-000000000001',
        '00000000-0000-0000-0000-000000000003',
        '20000000-0000-0000-0000-000000000001',
        'Đặt 200 bộ ấm chén in logo làm quà tặng hội nghị',
        'Cần đặt 200 bộ ấm chén men trắng hoặc men lam có in logo doanh nghiệp và hộp xi lót lụa.',
        200,
        'bộ',
        CURRENT_TIMESTAMP + INTERVAL '21 days',
        'BIDDING',
        '[]'::jsonb
    ),
    (
        '60000000-0000-0000-0000-000000000002',
        '00000000-0000-0000-0000-000000000003',
        '20000000-0000-0000-0000-000000000004',
        'Cung cấp 500 bát đĩa men hỏa biến cho chuỗi nhà hàng',
        'Cần báo giá sỉ bát tô, đĩa tròn và đĩa bầu dục men hỏa biến đồng bộ cho 2 chi nhánh tại Hà Nội.',
        500,
        'cái',
        CURRENT_TIMESTAMP + INTERVAL '30 days',
        'SENT',
        '["10000000-0000-0000-0000-000000000003"]'::jsonb
    )
ON CONFLICT (id) DO NOTHING;

INSERT INTO bids (id, quote_request_id, artisan_id, price_per_unit, total_price, estimated_days, note, delivery_terms, status)
VALUES
    (
        '70000000-0000-0000-0000-000000000001',
        '60000000-0000-0000-0000-000000000001',
        '10000000-0000-0000-0000-000000000001',
        420000.00,
        84000000.00,
        15,
        'Bao gồm chi phí làm khuôn in logo nung trong men và hộp quà tặng cao cấp.',
        'Giao hàng tận nơi nội thành Hà Nội, cọc trước 30%.',
        'PENDING'
    ),
    (
        '70000000-0000-0000-0000-000000000002',
        '60000000-0000-0000-0000-000000000001',
        '10000000-0000-0000-0000-000000000003',
        395000.00,
        79000000.00,
        18,
        'Men sứ trắng cao cấp chịu va đập tốt, có mẫu thử trước khi sản xuất hàng loạt.',
        'Miễn phí vận chuyển toàn quốc với đơn hàng từ 200 bộ.',
        'PENDING'
    )
ON CONFLICT (id) DO NOTHING;

-- 6. Đánh giá (Reviews)
INSERT INTO reviews (id, user_id, product_id, artisan_id, rating, comment, images)
VALUES
    ('80000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000003', '50000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000001', 5, 'Nước men lam rất trong và nét vẽ tay cực kỳ có hồn, đóng gói chống sốc cẩn thận.', '[]'::jsonb),
    ('80000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000003', '50000000-0000-0000-0000-000000000006', '10000000-0000-0000-0000-000000000003', 5, 'Bát đĩa cầm rất chắc tay, màu men hỏa biến ngoài đời đẹp hơn ảnh nhiều.', '[]'::jsonb),
    ('80000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000003', '50000000-0000-0000-0000-000000000003', '10000000-0000-0000-0000-000000000002', 4, 'Họa tiết đắp nổi sắc nét, xưởng giao hàng đúng hẹn.', '[]'::jsonb)
ON CONFLICT (id) DO NOTHING;

-- 7. Tin tức BQL Làng nghề (News)
INSERT INTO news (id, author_id, title, content, type, images, published_at)
VALUES
    (
        '90000000-0000-0000-0000-000000000001',
        '00000000-0000-0000-0000-000000000001',
        'Cập nhật giá đất sét trắng và cao lanh quý IV/2026',
        'Ban Quản lý Làng nghề Bát Tràng thông báo bảng giá tham khảo nguồn nguyên liệu đất sét Trúc Thôn và oxit tạo men nhằm hỗ trợ các xưởng chủ động kế hoạch sản xuất dịp cuối năm.',
        'PRICE',
        '[]'::jsonb,
        CURRENT_TIMESTAMP - INTERVAL '5 days'
    ),
    (
        '90000000-0000-0000-0000-000000000002',
        '00000000-0000-0000-0000-000000000001',
        'Lịch bảo trì lưới điện khu vực Thôn Giang Cao tháng này',
        'Điện lực Gia Lâm thông báo cắt điện bảo trì trạm biến áp khu vực Thôn Giang Cao từ 07:00 đến 11:30 ngày Chủ Nhật tuần tới. Các xưởng sử dụng lò nung điện/gas lưu ý sắp xếp lịch nung phù hợp.',
        'SCHEDULE',
        '[]'::jsonb,
        CURRENT_TIMESTAMP - INTERVAL '2 days'
    ),
    (
        '90000000-0000-0000-0000-000000000003',
        '00000000-0000-0000-0000-000000000001',
        'Chính sách hỗ trợ dán tem QR truy xuất nguồn gốc gốm Bát Tràng',
        'Các xưởng nghệ nhân đã được phê duyệt trên hệ thống vCraft được cấp miễn phí 1.000 tem QR truy xuất nguồn gốc lô sản xuất trong chương trình chuyển đổi số làng nghề.',
        'POLICY',
        '[]'::jsonb,
        CURRENT_TIMESTAMP - INTERVAL '1 day'
    )
ON CONFLICT (id) DO NOTHING;

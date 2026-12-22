-- V7: Seed demo news for the craft village

INSERT INTO news (id, author_id, title, content, type, images, published_at)
SELECT
    ('40000000-0000-0000-0000-' || LPAD(n::text, 12, '0'))::uuid,
    '00000000-0000-0000-0000-000000000001'::uuid,
    CASE ((n - 1) % 5)
        WHEN 0 THEN 'Cập nhật giá nguyên liệu đất và men gốm tháng ' || n
        WHEN 1 THEN 'Lịch hoạt động lò nung tập trung tuần ' || n
        WHEN 2 THEN 'Hướng dẫn bảo quản sản phẩm gốm Bát Tràng'
        WHEN 3 THEN 'Chính sách hỗ trợ nghệ nhân và hộ sản xuất năm 2026'
        ELSE 'Không gian văn hóa và câu chuyện làng nghề Bát Tràng'
    END,
    CASE ((n - 1) % 5)
        WHEN 0 THEN 'Ban quản lý cập nhật thông tin giá đất sét, cao lanh và các loại men đang được sử dụng tại làng nghề. Các xưởng chủ động theo dõi để lập kế hoạch sản xuất.'
        WHEN 1 THEN 'Thông báo lịch vận hành lò nung và thời gian tiếp nhận sản phẩm. Các xưởng vui lòng đăng ký trước để được sắp xếp lịch phù hợp.'
        WHEN 2 THEN 'Sản phẩm gốm nên được lau bằng khăn mềm, tránh va đập mạnh và thay đổi nhiệt độ đột ngột để giữ màu men bền đẹp trong thời gian dài.'
        WHEN 3 THEN 'Thông tin chương trình hỗ trợ đào tạo, quảng bá sản phẩm và chuyển đổi số dành cho nghệ nhân, hộ sản xuất trong làng nghề.'
        ELSE 'Bát Tràng là nơi lưu giữ nhiều kỹ thuật tạo hình, trang trí và nung gốm truyền thống qua nhiều thế hệ nghệ nhân.'
    END,
    CASE ((n - 1) % 5)
        WHEN 0 THEN 'price'
        WHEN 1 THEN 'schedule'
        WHEN 2 THEN 'policy'
        WHEN 3 THEN 'policy'
        ELSE 'schedule'
    END,
    '["https://images.unsplash.com/photo-1572119865084-43c285814d63?w=1200"]'::jsonb,
    CURRENT_TIMESTAMP - (n || ' days')::interval
FROM generate_series(1, 20) AS n
ON CONFLICT (id) DO NOTHING;

-- V13: Đồng bộ trạng thái Đơn hàng <-> Yêu cầu báo giá qua Lô sản xuất (Batch)
-- Luồng: Admin xác nhận giao (orders: DELIVERED) -> yêu cầu chuyển Đã giao -> Khách xác nhận nhận hàng -> Hoàn thành.

-- 1) Gắn batch_id cho các đơn được tạo tự động từ lô hoàn thành (trước khi code ghi batch_id khi tạo đơn).
--    Khớp theo ghi chú sinh tự động + người mua + tổng tiền = giá thầu đã chấp nhận của yêu cầu.
UPDATE orders o
SET batch_id = b.id
FROM batches b
JOIN quote_requests qr ON qr.id = b.quote_request_id
WHERE o.batch_id IS NULL
  AND o.note = 'Đơn hàng tự động chuyển từ lô hoàn thành 6 công đoạn: ' || b.name
  AND o.buyer_id = qr.buyer_id
  AND o.total_amount = COALESCE((SELECT bd.total_price FROM bids bd WHERE bd.id = qr.accepted_bid_id), 0);

-- 2) Đơn đã được giao (DELIVERED) nhưng yêu cầu liên kết vẫn đang sản xuất -> chuyển yêu cầu sang DELIVERED.
UPDATE quote_requests qr
SET status = 'DELIVERED',
    version = qr.version + 1,
    updated_at = CURRENT_TIMESTAMP
WHERE qr.status = 'IN_PRODUCTION'
  AND EXISTS (
      SELECT 1
      FROM batches b
      JOIN orders o ON o.batch_id = b.id
      WHERE b.quote_request_id = qr.id
        AND o.status = 'DELIVERED'
  );

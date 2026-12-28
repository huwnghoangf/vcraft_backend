-- V12: Allow order_items without retail product_id (for batch/quote orders) and backfill 6-stage completed batches into orders
ALTER TABLE order_items
    ALTER COLUMN product_id DROP NOT NULL;

ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS batch_id UUID REFERENCES batches(id) ON DELETE SET NULL;

-- Mark any existing batch with >= 6 production logs as COMPLETED and create an Order if not yet created
UPDATE batches b
SET status = 'COMPLETED', updated_at = CURRENT_TIMESTAMP
WHERE status <> 'COMPLETED'
  AND (SELECT COUNT(*) FROM production_logs l WHERE l.batch_id = b.id) >= 6;

DO $$
DECLARE
    rec RECORD;
    new_order_id UUID;
    v_buyer_id UUID;
    v_total NUMERIC(15, 2);
    v_unit_price NUMERIC(15, 2);
    v_addr TEXT;
BEGIN
    FOR rec IN
        SELECT b.id AS batch_id, b.artisan_id, b.quote_request_id, b.name, b.quantity,
               ap.user_id AS artisan_user_id, ap.workshop_name
        FROM batches b
        JOIN artisan_profiles ap ON ap.id = b.artisan_id
        WHERE (SELECT COUNT(*) FROM production_logs l WHERE l.batch_id = b.id) >= 6
          AND NOT EXISTS (SELECT 1 FROM orders o WHERE o.batch_id = b.id)
    LOOP
        v_buyer_id := rec.artisan_user_id;
        v_total := 0;
        v_addr := 'Xưởng gốm ' || rec.workshop_name;

        IF rec.quote_request_id IS NOT NULL THEN
            SELECT qr.buyer_id, 'Theo yêu cầu báo giá: ' || qr.title,
                   COALESCE((SELECT bd.total_price FROM bids bd WHERE bd.id = qr.accepted_bid_id), 0)
            INTO v_buyer_id, v_addr, v_total
            FROM quote_requests qr
            WHERE qr.id = rec.quote_request_id;
        END IF;

        v_unit_price := CASE WHEN rec.quantity > 0 THEN ROUND(v_total / rec.quantity, 2) ELSE 0 END;
        new_order_id := gen_random_uuid();

        INSERT INTO orders (id, buyer_id, batch_id, shipping_address, payment_method, note, status, total_amount)
        VALUES (
            new_order_id,
            v_buyer_id,
            rec.batch_id,
            v_addr,
            'COD',
            'Đơn hàng tự động chuyển từ lô hoàn thành 6 công đoạn: ' || rec.name,
            'PENDING',
            v_total
        );

        INSERT INTO order_items (id, order_id, product_id, artisan_id, product_name, price, quantity)
        VALUES (
            gen_random_uuid(),
            new_order_id,
            NULL,
            rec.artisan_id,
            rec.name,
            v_unit_price,
            rec.quantity
        );
    END LOOP;
END $$;

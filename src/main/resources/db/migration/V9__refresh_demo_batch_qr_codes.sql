-- V9: Force demo batches to regenerate QR codes with the backend trace URL.
-- The QR image itself is generated lazily by BatchService on the next QR request.
UPDATE batches
SET qr_code_url = NULL,
    updated_at = CURRENT_TIMESTAMP
WHERE id IN (
    '40000000-0000-0000-0000-000000000001',
    '40000000-0000-0000-0000-000000000002',
    '40000000-0000-0000-0000-000000000003'
);

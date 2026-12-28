-- V11: Link production batches to wholesale quote requests so buyers can track ceramic progress via QR
ALTER TABLE batches
    ADD COLUMN IF NOT EXISTS quote_request_id UUID REFERENCES quote_requests(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_batches_quote_request ON batches(quote_request_id);

ALTER TABLE payment_transactions
    ADD COLUMN IF NOT EXISTS provider_event_id VARCHAR(160);

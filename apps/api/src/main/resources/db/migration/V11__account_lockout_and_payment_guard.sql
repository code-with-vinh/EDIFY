-- Account lockout support
ALTER TABLE users ADD COLUMN IF NOT EXISTS failed_login_attempts INTEGER NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN IF NOT EXISTS locked_until TIMESTAMPTZ;

-- Prevent duplicate PENDING orders for the same learner + plan
CREATE UNIQUE INDEX IF NOT EXISTS uq_payment_order_pending_learner_plan
    ON payment_orders (learner_user_id, subscription_plan_id)
    WHERE status IN ('PENDING', 'CHECKOUT_OPENED');

-- Performance indexes for payment queries
CREATE INDEX IF NOT EXISTS idx_payment_orders_learner_status
    ON payment_orders (learner_user_id, status);

CREATE INDEX IF NOT EXISTS idx_payment_transactions_order_id
    ON payment_transactions (payment_order_id);

CREATE INDEX IF NOT EXISTS idx_payment_transactions_idempotency
    ON payment_transactions (idempotency_key) WHERE idempotency_key IS NOT NULL;

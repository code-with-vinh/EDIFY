ALTER TABLE vocabulary_terms ADD COLUMN IF NOT EXISTS access_label VARCHAR(30) NOT NULL DEFAULT 'FREE';
ALTER TABLE grammar_lessons ADD COLUMN IF NOT EXISTS access_label VARCHAR(30) NOT NULL DEFAULT 'FREE';
ALTER TABLE listening_lessons ADD COLUMN IF NOT EXISTS access_label VARCHAR(30) NOT NULL DEFAULT 'FREE';
ALTER TABLE reading_lessons ADD COLUMN IF NOT EXISTS access_label VARCHAR(30) NOT NULL DEFAULT 'FREE';
ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS access_label VARCHAR(30) NOT NULL DEFAULT 'FREE';

ALTER TABLE vocabulary_terms DROP CONSTRAINT IF EXISTS ck_vocabulary_terms_access_label;
ALTER TABLE vocabulary_terms ADD CONSTRAINT ck_vocabulary_terms_access_label CHECK (access_label IN ('FREE', 'PREMIUM'));
ALTER TABLE grammar_lessons DROP CONSTRAINT IF EXISTS ck_grammar_lessons_access_label;
ALTER TABLE grammar_lessons ADD CONSTRAINT ck_grammar_lessons_access_label CHECK (access_label IN ('FREE', 'PREMIUM'));
ALTER TABLE listening_lessons DROP CONSTRAINT IF EXISTS ck_listening_lessons_access_label;
ALTER TABLE listening_lessons ADD CONSTRAINT ck_listening_lessons_access_label CHECK (access_label IN ('FREE', 'PREMIUM'));
ALTER TABLE reading_lessons DROP CONSTRAINT IF EXISTS ck_reading_lessons_access_label;
ALTER TABLE reading_lessons ADD CONSTRAINT ck_reading_lessons_access_label CHECK (access_label IN ('FREE', 'PREMIUM'));
ALTER TABLE quizzes DROP CONSTRAINT IF EXISTS ck_quizzes_access_label;
ALTER TABLE quizzes ADD CONSTRAINT ck_quizzes_access_label CHECK (access_label IN ('FREE', 'PREMIUM'));

CREATE TABLE IF NOT EXISTS subscription_plans (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(60) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    duration_days INTEGER NOT NULL,
    price_amount NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    benefits JSONB NOT NULL DEFAULT '[]'::jsonb,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_subscription_plans_duration CHECK (duration_days > 0),
    CONSTRAINT ck_subscription_plans_price CHECK (price_amount >= 0)
);

ALTER TABLE subscription_plans ADD COLUMN IF NOT EXISTS duration_days INTEGER NOT NULL DEFAULT 30;
ALTER TABLE subscription_plans ADD COLUMN IF NOT EXISTS benefits JSONB NOT NULL DEFAULT '[]'::jsonb;
ALTER TABLE subscription_plans ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE subscription_plans ADD COLUMN IF NOT EXISTS sort_order INTEGER NOT NULL DEFAULT 0;
UPDATE subscription_plans SET duration_days = 1 WHERE duration_days <= 0;
ALTER TABLE subscription_plans DROP CONSTRAINT IF EXISTS ck_subscription_plans_duration;
ALTER TABLE subscription_plans ADD CONSTRAINT ck_subscription_plans_duration CHECK (duration_days > 0);
ALTER TABLE subscription_plans DROP CONSTRAINT IF EXISTS ck_subscription_plans_price;
ALTER TABLE subscription_plans ADD CONSTRAINT ck_subscription_plans_price CHECK (price_amount >= 0);

INSERT INTO subscription_plans (code, name, duration_days, price_amount, benefits, sort_order)
VALUES
    ('WEEKLY', 'Weekly Premium', 7, 49000, '["Premium content", "Unlimited quizzes", "Advanced progress analytics"]'::jsonb, 10),
    ('MONTHLY', '1-Month Premium', 30, 149000, '["Premium content", "Unlimited quizzes", "Advanced progress analytics"]'::jsonb, 20),
    ('TWO_MONTH', '2-Month Premium', 60, 269000, '["Premium content", "Unlimited quizzes", "Advanced progress analytics"]'::jsonb, 30),
    ('THREE_MONTH', '3-Month Premium', 90, 379000, '["Premium content", "Unlimited quizzes", "Advanced progress analytics"]'::jsonb, 40),
    ('SIX_MONTH', '6-Month Premium', 180, 699000, '["Premium content", "Unlimited quizzes", "Advanced progress analytics"]'::jsonb, 50),
    ('YEARLY', 'Yearly Premium', 365, 1199000, '["Premium content", "Unlimited quizzes", "Advanced progress analytics"]'::jsonb, 60)
ON CONFLICT (code) DO UPDATE SET
    name = EXCLUDED.name,
    duration_days = EXCLUDED.duration_days,
    price_amount = EXCLUDED.price_amount,
    benefits = EXCLUDED.benefits,
    active = TRUE,
    sort_order = EXCLUDED.sort_order,
    updated_at = now();

UPDATE subscription_plans
SET active = FALSE,
    updated_at = now()
WHERE code NOT IN ('WEEKLY', 'MONTHLY', 'TWO_MONTH', 'THREE_MONTH', 'SIX_MONTH', 'YEARLY');

CREATE TABLE IF NOT EXISTS payment_orders (
    id BIGSERIAL PRIMARY KEY,
    order_code VARCHAR(80) NOT NULL UNIQUE,
    learner_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    subscription_plan_id BIGINT NOT NULL REFERENCES subscription_plans(id),
    amount NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    payos_payment_link_id VARCHAR(120),
    payos_checkout_url TEXT,
    payos_reference VARCHAR(120),
    verification_summary TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    paid_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    CONSTRAINT ck_payment_orders_status CHECK (status IN ('PENDING', 'CHECKOUT_OPENED', 'CANCELLED', 'FAILED', 'SUCCESS', 'EXPIRED'))
);

CREATE TABLE IF NOT EXISTS payment_transactions (
    id BIGSERIAL PRIMARY KEY,
    payment_order_id BIGINT REFERENCES payment_orders(id) ON DELETE SET NULL,
    provider VARCHAR(30) NOT NULL DEFAULT 'PAYOS',
    provider_event_id VARCHAR(160),
    payos_reference VARCHAR(120),
    event_type VARCHAR(80),
    status VARCHAR(40),
    raw_summary JSONB NOT NULL DEFAULT '{}'::jsonb,
    signature_valid BOOLEAN NOT NULL DEFAULT FALSE,
    idempotency_key VARCHAR(180) UNIQUE,
    changed_subscription BOOLEAN NOT NULL DEFAULT FALSE,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    processed_at TIMESTAMPTZ
);

ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS payment_order_id BIGINT REFERENCES payment_orders(id) ON DELETE SET NULL;
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS payos_reference VARCHAR(120);
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS event_type VARCHAR(80);
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS raw_summary JSONB NOT NULL DEFAULT '{}'::jsonb;
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS signature_valid BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS idempotency_key VARCHAR(180);
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS changed_subscription BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS received_at TIMESTAMPTZ NOT NULL DEFAULT now();
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS processed_at TIMESTAMPTZ;
ALTER TABLE payment_transactions DROP CONSTRAINT IF EXISTS ck_payment_transactions_status;
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_name = 'payment_transactions'
          AND column_name = 'user_id'
    ) THEN
        ALTER TABLE payment_transactions ALTER COLUMN user_id DROP NOT NULL;
    END IF;
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_name = 'payment_transactions'
          AND column_name = 'amount'
    ) THEN
        ALTER TABLE payment_transactions ALTER COLUMN amount DROP NOT NULL;
    END IF;
END $$;
CREATE UNIQUE INDEX IF NOT EXISTS uq_payment_transactions_idempotency_key ON payment_transactions(idempotency_key);

CREATE TABLE IF NOT EXISTS user_subscriptions (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL DEFAULT 'FREE',
    current_period_start TIMESTAMPTZ,
    current_period_end TIMESTAMPTZ,
    source_payment_order_id BIGINT REFERENCES payment_orders(id) ON DELETE SET NULL,
    last_extended_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_user_subscriptions_status CHECK (status IN ('FREE', 'ACTIVE', 'EXPIRED', 'CANCELLED'))
);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_name = 'user_subscriptions'
          AND column_name = 'plan_id'
    ) THEN
        ALTER TABLE user_subscriptions ALTER COLUMN plan_id DROP NOT NULL;
    END IF;
END $$;
ALTER TABLE user_subscriptions ADD COLUMN IF NOT EXISTS source_payment_order_id BIGINT REFERENCES payment_orders(id) ON DELETE SET NULL;
ALTER TABLE user_subscriptions ADD COLUMN IF NOT EXISTS last_extended_at TIMESTAMPTZ;
ALTER TABLE user_subscriptions DROP CONSTRAINT IF EXISTS ck_user_subscriptions_status;
ALTER TABLE user_subscriptions ADD CONSTRAINT ck_user_subscriptions_status CHECK (status IN ('FREE', 'ACTIVE', 'EXPIRED', 'CANCELLED'));
CREATE UNIQUE INDEX IF NOT EXISTS uq_user_subscriptions_user_id ON user_subscriptions(user_id);

CREATE TABLE IF NOT EXISTS import_jobs (
    id BIGSERIAL PRIMARY KEY,
    content_type VARCHAR(30) NOT NULL,
    file_name TEXT NOT NULL,
    file_extension VARCHAR(20) NOT NULL,
    mime_type VARCHAR(120) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    import_mode VARCHAR(20) NOT NULL DEFAULT 'PARTIAL',
    status VARCHAR(40) NOT NULL DEFAULT 'PREVIEWED',
    importer_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    total_rows INTEGER NOT NULL DEFAULT 0,
    valid_rows INTEGER NOT NULL DEFAULT 0,
    invalid_rows INTEGER NOT NULL DEFAULT 0,
    duplicate_rows INTEGER NOT NULL DEFAULT 0,
    warning_rows INTEGER NOT NULL DEFAULT 0,
    success_count INTEGER NOT NULL DEFAULT 0,
    failed_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    confirmed_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    CONSTRAINT ck_import_jobs_content_type CHECK (content_type IN ('VOCABULARY', 'GRAMMAR', 'LISTENING', 'READING', 'QUIZ')),
    CONSTRAINT ck_import_jobs_mode CHECK (import_mode IN ('PARTIAL', 'STRICT')),
    CONSTRAINT ck_import_jobs_status CHECK (status IN ('PREVIEWED', 'CONFIRMED', 'PARTIALLY_IMPORTED', 'FAILED', 'CANCELLED'))
);

CREATE TABLE IF NOT EXISTS import_preview_rows (
    id BIGSERIAL PRIMARY KEY,
    import_job_id BIGINT NOT NULL REFERENCES import_jobs(id) ON DELETE CASCADE,
    row_number INTEGER NOT NULL,
    content_type VARCHAR(30) NOT NULL,
    normalized_payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    validation_status VARCHAR(20) NOT NULL,
    duplicate_status VARCHAR(50) NOT NULL DEFAULT 'NONE',
    warning_messages JSONB NOT NULL DEFAULT '[]'::jsonb,
    corrected_payload JSONB,
    created_content_type VARCHAR(30),
    created_content_id BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_import_preview_rows_validation CHECK (validation_status IN ('VALID', 'INVALID')),
    CONSTRAINT ck_import_preview_rows_duplicate CHECK (duplicate_status IN ('NONE', 'DUPLICATE_IN_FILE', 'DUPLICATE_EXISTING_CONTENT'))
);

CREATE TABLE IF NOT EXISTS import_row_errors (
    id BIGSERIAL PRIMARY KEY,
    import_job_id BIGINT NOT NULL REFERENCES import_jobs(id) ON DELETE CASCADE,
    preview_row_id BIGINT REFERENCES import_preview_rows(id) ON DELETE CASCADE,
    row_number INTEGER,
    field_name VARCHAR(120),
    error_code VARCHAR(80) NOT NULL,
    message TEXT NOT NULL,
    severity VARCHAR(20) NOT NULL DEFAULT 'ERROR',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_import_row_errors_severity CHECK (severity IN ('ERROR', 'WARNING'))
);

CREATE TABLE IF NOT EXISTS learner_preferences (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    level VARCHAR(10) NOT NULL,
    goal VARCHAR(50) NOT NULL,
    daily_target_type VARCHAR(20) NOT NULL,
    daily_target_value INTEGER NOT NULL,
    timezone VARCHAR(80),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_learner_preferences_level CHECK (level IN ('A1', 'A2', 'B1', 'B2', 'C1')),
    CONSTRAINT ck_learner_preferences_goal CHECK (goal IN ('COMMUNICATION', 'EXAM_PREPARATION', 'VOCABULARY_IMPROVEMENT', 'GRAMMAR_IMPROVEMENT', 'LISTENING_IMPROVEMENT', 'READING_IMPROVEMENT')),
    CONSTRAINT ck_learner_preferences_target CHECK (daily_target_type IN ('MINUTES', 'WORDS', 'QUIZZES') AND daily_target_value > 0)
);

CREATE TABLE IF NOT EXISTS bookmarks (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content_type VARCHAR(30) NOT NULL,
    content_id BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_bookmarks_user_content UNIQUE (user_id, content_type, content_id),
    CONSTRAINT ck_bookmarks_content_type CHECK (content_type IN ('VOCABULARY', 'GRAMMAR', 'LISTENING', 'READING', 'QUIZ'))
);

CREATE TABLE IF NOT EXISTS vocabulary_review_items (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    vocabulary_item_id BIGINT NOT NULL REFERENCES vocabulary_terms(id) ON DELETE CASCADE,
    due_date DATE NOT NULL,
    last_review_result VARCHAR(30),
    next_review_interval_days INTEGER,
    review_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_reviewed_at TIMESTAMPTZ,
    CONSTRAINT uq_vocabulary_review_user_item UNIQUE (user_id, vocabulary_item_id),
    CONSTRAINT ck_vocabulary_review_result CHECK (last_review_result IS NULL OR last_review_result IN ('REMEMBERED', 'MISSED'))
);

CREATE TABLE IF NOT EXISTS study_activities (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    activity_type VARCHAR(40) NOT NULL,
    content_type VARCHAR(30),
    content_id BIGINT,
    quantity INTEGER,
    duration_minutes INTEGER,
    activity_date DATE NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_study_activities_type CHECK (activity_type IN ('VOCABULARY_LEARNED', 'VOCABULARY_REVIEWED', 'LESSON_COMPLETED', 'QUIZ_ATTEMPTED', 'READING_ATTEMPTED', 'LISTENING_ATTEMPTED'))
);

CREATE TABLE IF NOT EXISTS recommendation_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content_type VARCHAR(30),
    content_id BIGINT,
    reason VARCHAR(40) NOT NULL,
    priority INTEGER NOT NULL DEFAULT 0,
    access_label VARCHAR(30) NOT NULL DEFAULT 'FREE',
    available_to_learner BOOLEAN NOT NULL DEFAULT TRUE,
    generated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_recommendation_logs_reason CHECK (reason IN ('DUE_REVIEW', 'WEAK_SKILL', 'GOAL_MATCH', 'LEVEL_MATCH', 'INCOMPLETE_CONTENT')),
    CONSTRAINT ck_recommendation_logs_access CHECK (access_label IN ('FREE', 'PREMIUM'))
);

CREATE INDEX IF NOT EXISTS idx_payment_orders_learner_created ON payment_orders(learner_user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_payment_transactions_order_received ON payment_transactions(payment_order_id, received_at DESC);
CREATE INDEX IF NOT EXISTS idx_import_jobs_importer_created ON import_jobs(importer_user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_import_preview_rows_job ON import_preview_rows(import_job_id, row_number);
CREATE INDEX IF NOT EXISTS idx_bookmarks_user ON bookmarks(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_vocabulary_review_due ON vocabulary_review_items(user_id, due_date);
CREATE INDEX IF NOT EXISTS idx_study_activities_user_date ON study_activities(user_id, activity_date DESC);
CREATE INDEX IF NOT EXISTS idx_recommendation_logs_user_generated ON recommendation_logs(user_id, generated_at DESC);

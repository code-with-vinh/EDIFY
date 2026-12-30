ALTER TABLE learner_preferences ADD COLUMN IF NOT EXISTS focus_areas TEXT;

ALTER TABLE learner_preferences DROP CONSTRAINT IF EXISTS ck_learner_preferences_goal;
ALTER TABLE learner_preferences ADD CONSTRAINT ck_learner_preferences_goal CHECK (
    goal IN (
        'COMMUNICATION',
        'EXAM_PREPARATION',
        'VOCABULARY_IMPROVEMENT',
        'GRAMMAR_IMPROVEMENT',
        'LISTENING_IMPROVEMENT',
        'READING_IMPROVEMENT',
        'SPEAKING_SHADOWING'
    )
);

UPDATE learner_preferences
SET focus_areas = goal
WHERE focus_areas IS NULL AND goal IS NOT NULL;

CREATE TABLE IF NOT EXISTS currency_wallets (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    balance INTEGER NOT NULL DEFAULT 0,
    total_earned INTEGER NOT NULL DEFAULT 0,
    total_spent INTEGER NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_currency_wallets_balance CHECK (balance >= 0),
    CONSTRAINT ck_currency_wallets_total_earned CHECK (total_earned >= 0),
    CONSTRAINT ck_currency_wallets_total_spent CHECK (total_spent >= 0)
);

INSERT INTO currency_wallets (user_id, balance, total_earned, total_spent)
SELECT id, 0, 0, 0
FROM users
ON CONFLICT (user_id) DO NOTHING;

CREATE TABLE IF NOT EXISTS currency_transactions (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type VARCHAR(20) NOT NULL,
    amount INTEGER NOT NULL,
    source_type VARCHAR(80) NOT NULL,
    source_id BIGINT,
    description TEXT NOT NULL,
    balance_after INTEGER NOT NULL,
    deduplication_key VARCHAR(255) UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_currency_transactions_type CHECK (type IN ('EARN', 'SPEND', 'REFUND', 'ADJUST')),
    CONSTRAINT ck_currency_transactions_amount CHECK (amount >= 0),
    CONSTRAINT ck_currency_transactions_balance_after CHECK (balance_after >= 0)
);

CREATE INDEX IF NOT EXISTS idx_currency_transactions_user_created
    ON currency_transactions(user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS avatar_items (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    category VARCHAR(40) NOT NULL,
    rarity VARCHAR(30) NOT NULL,
    price INTEGER NOT NULL,
    asset_url TEXT NOT NULL,
    preview_url TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_avatar_items_category CHECK (category IN ('HAIR', 'FACE', 'SHIRT', 'PANTS', 'SHOES', 'ACCESSORY', 'HAT', 'BACKGROUND', 'PET', 'HAND_ITEM')),
    CONSTRAINT ck_avatar_items_rarity CHECK (rarity IN ('COMMON', 'RARE', 'EPIC', 'LEGENDARY')),
    CONSTRAINT ck_avatar_items_status CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED')),
    CONSTRAINT ck_avatar_items_price CHECK (price >= 0)
);

CREATE INDEX IF NOT EXISTS idx_avatar_items_status_category
    ON avatar_items(status, category, id);

CREATE TABLE IF NOT EXISTS user_avatar_items (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    item_id BIGINT NOT NULL REFERENCES avatar_items(id) ON DELETE RESTRICT,
    purchased_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    purchase_price INTEGER NOT NULL,
    CONSTRAINT uq_user_avatar_items_user_item UNIQUE (user_id, item_id),
    CONSTRAINT ck_user_avatar_items_purchase_price CHECK (purchase_price >= 0)
);

CREATE TABLE IF NOT EXISTS user_avatar_equipment (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category VARCHAR(40) NOT NULL,
    item_id BIGINT NOT NULL REFERENCES avatar_items(id) ON DELETE RESTRICT,
    equipped_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_user_avatar_equipment_user_category UNIQUE (user_id, category),
    CONSTRAINT ck_user_avatar_equipment_category CHECK (category IN ('HAIR', 'FACE', 'SHIRT', 'PANTS', 'SHOES', 'ACCESSORY', 'HAT', 'BACKGROUND', 'PET', 'HAND_ITEM'))
);

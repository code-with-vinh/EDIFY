CREATE TABLE IF NOT EXISTS vocabulary_progress (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    vocabulary_item_id BIGINT NOT NULL REFERENCES vocabulary_terms(id) ON DELETE CASCADE,
    learned_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_vocabulary_progress_user_item UNIQUE (user_id, vocabulary_item_id)
);

CREATE INDEX IF NOT EXISTS idx_vocabulary_progress_user
    ON vocabulary_progress(user_id, learned_at DESC);

CREATE TABLE IF NOT EXISTS vocabulary_learning_sessions (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    topic VARCHAR(120),
    level VARCHAR(20),
    requested_word_count INTEGER NOT NULL,
    actual_word_count INTEGER NOT NULL DEFAULT 0,
    review_mode BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(30) NOT NULL DEFAULT 'IN_PROGRESS',
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_vocabulary_sessions_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT ck_vocabulary_sessions_requested_count CHECK (requested_word_count > 0),
    CONSTRAINT ck_vocabulary_sessions_actual_count CHECK (actual_word_count >= 0)
);

CREATE TABLE IF NOT EXISTS vocabulary_learning_session_items (
    id BIGSERIAL PRIMARY KEY,
    session_id BIGINT NOT NULL REFERENCES vocabulary_learning_sessions(id) ON DELETE CASCADE,
    vocabulary_item_id BIGINT NOT NULL REFERENCES vocabulary_terms(id) ON DELETE CASCADE,
    item_order INTEGER NOT NULL DEFAULT 0,
    flipped BOOLEAN NOT NULL DEFAULT FALSE,
    response VARCHAR(30),
    answered_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_vocabulary_session_item UNIQUE (session_id, vocabulary_item_id),
    CONSTRAINT ck_vocabulary_session_item_response CHECK (response IS NULL OR response IN ('ALREADY_KNOWN', 'NOT_KNOWN', 'EASY', 'HARD'))
);

CREATE TABLE IF NOT EXISTS vocabulary_review_states (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    vocabulary_item_id BIGINT NOT NULL REFERENCES vocabulary_terms(id) ON DELETE CASCADE,
    mastery_score INTEGER NOT NULL DEFAULT 0,
    known_count INTEGER NOT NULL DEFAULT 0,
    unknown_count INTEGER NOT NULL DEFAULT 0,
    easy_count INTEGER NOT NULL DEFAULT 0,
    hard_count INTEGER NOT NULL DEFAULT 0,
    last_response VARCHAR(30),
    last_reviewed_at TIMESTAMPTZ,
    next_review_at TIMESTAMPTZ,
    review_due BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(30) NOT NULL DEFAULT 'NEW',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_vocabulary_review_states_user_item UNIQUE (user_id, vocabulary_item_id),
    CONSTRAINT ck_vocabulary_review_states_score CHECK (mastery_score >= 0 AND mastery_score <= 100),
    CONSTRAINT ck_vocabulary_review_states_response CHECK (last_response IS NULL OR last_response IN ('ALREADY_KNOWN', 'NOT_KNOWN', 'EASY', 'HARD')),
    CONSTRAINT ck_vocabulary_review_states_status CHECK (status IN ('NEW', 'LEARNING', 'REVIEWING', 'MASTERED', 'HARD'))
);

ALTER TABLE study_activities ADD COLUMN IF NOT EXISTS module VARCHAR(30);
ALTER TABLE study_activities ADD COLUMN IF NOT EXISTS target_title VARCHAR(255);
ALTER TABLE study_activities ADD COLUMN IF NOT EXISTS summary TEXT;
ALTER TABLE study_activities ADD COLUMN IF NOT EXISTS score NUMERIC(6, 2);
ALTER TABLE study_activities ADD COLUMN IF NOT EXISTS metadata_json TEXT;
ALTER TABLE study_activities ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now();

ALTER TABLE study_activities DROP CONSTRAINT IF EXISTS ck_study_activities_type;
ALTER TABLE study_activities ADD CONSTRAINT ck_study_activities_type CHECK (activity_type IN (
    'VOCABULARY_LEARNED',
    'VOCABULARY_REVIEWED',
    'LESSON_COMPLETED',
    'QUIZ_ATTEMPTED',
    'READING_ATTEMPTED',
    'LISTENING_ATTEMPTED',
    'VOCABULARY_VIEWED',
    'VOCABULARY_SESSION_STARTED',
    'VOCABULARY_SESSION_COMPLETED',
    'VOCABULARY_BOOKMARKED',
    'VOCABULARY_UNBOOKMARKED',
    'GRAMMAR_LESSON_COMPLETED',
    'LISTENING_SUBMITTED',
    'READING_SUBMITTED',
    'QUIZ_SUBMITTED',
    'PROGRESS_VIEWED',
    'PREFERENCES_UPDATED'
));

ALTER TABLE study_activities DROP CONSTRAINT IF EXISTS ck_study_activities_module;
ALTER TABLE study_activities ADD CONSTRAINT ck_study_activities_module CHECK (
    module IS NULL OR module IN ('VOCABULARY', 'GRAMMAR', 'LISTENING', 'READING', 'QUIZ', 'PROGRESS', 'DASHBOARD', 'PREFERENCES')
);

CREATE INDEX IF NOT EXISTS idx_vocabulary_sessions_user_status ON vocabulary_learning_sessions(user_id, status, started_at DESC);
CREATE INDEX IF NOT EXISTS idx_vocabulary_session_items_session ON vocabulary_learning_session_items(session_id, item_order ASC);
CREATE INDEX IF NOT EXISTS idx_vocabulary_review_states_user_status ON vocabulary_review_states(user_id, status);
CREATE INDEX IF NOT EXISTS idx_vocabulary_review_states_due ON vocabulary_review_states(user_id, next_review_at);
CREATE INDEX IF NOT EXISTS idx_study_activities_user_created ON study_activities(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_study_activities_user_module ON study_activities(user_id, module, created_at DESC);

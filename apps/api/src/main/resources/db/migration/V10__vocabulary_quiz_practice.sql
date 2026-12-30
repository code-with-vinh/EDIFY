CREATE TABLE IF NOT EXISTS vocabulary_quiz_sessions (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    direction VARCHAR(30) NOT NULL,
    word_type VARCHAR(60),
    level VARCHAR(30),
    topic VARCHAR(120),
    word_source VARCHAR(40) NOT NULL,
    requested_count INTEGER NOT NULL,
    actual_count INTEGER NOT NULL,
    status VARCHAR(30) NOT NULL,
    score_percent NUMERIC(6, 2),
    correct_count INTEGER NOT NULL DEFAULT 0,
    wrong_count INTEGER NOT NULL DEFAULT 0,
    original_session_id BIGINT REFERENCES vocabulary_quiz_sessions(id) ON DELETE SET NULL,
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_vocabulary_quiz_sessions_direction CHECK (direction IN ('WORD_TO_MEANING', 'MEANING_TO_WORD', 'MIXED')),
    CONSTRAINT ck_vocabulary_quiz_sessions_word_source CHECK (word_source IN ('NEW_WORDS', 'REVIEW_WORDS', 'BOOKMARKED_WORDS', 'LEARNED_WORDS', 'ALL_ACCESSIBLE_WORDS')),
    CONSTRAINT ck_vocabulary_quiz_sessions_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'EXPIRED')),
    CONSTRAINT ck_vocabulary_quiz_sessions_requested_count CHECK (requested_count IN (5, 10, 15, 20, 30)),
    CONSTRAINT ck_vocabulary_quiz_sessions_actual_count CHECK (actual_count > 0),
    CONSTRAINT ck_vocabulary_quiz_sessions_counts CHECK (correct_count >= 0 AND wrong_count >= 0),
    CONSTRAINT ck_vocabulary_quiz_sessions_score CHECK (score_percent IS NULL OR (score_percent >= 0 AND score_percent <= 100))
);

CREATE INDEX IF NOT EXISTS idx_vocabulary_quiz_sessions_user_status
    ON vocabulary_quiz_sessions(user_id, status, started_at DESC);

CREATE INDEX IF NOT EXISTS idx_vocabulary_quiz_sessions_user_completed
    ON vocabulary_quiz_sessions(user_id, completed_at DESC);

CREATE INDEX IF NOT EXISTS idx_vocabulary_quiz_sessions_original
    ON vocabulary_quiz_sessions(original_session_id);

CREATE TABLE IF NOT EXISTS vocabulary_quiz_questions (
    id BIGSERIAL PRIMARY KEY,
    session_id BIGINT NOT NULL REFERENCES vocabulary_quiz_sessions(id) ON DELETE CASCADE,
    vocabulary_id BIGINT NOT NULL REFERENCES vocabulary_terms(id) ON DELETE RESTRICT,
    question_type VARCHAR(30) NOT NULL,
    question_text TEXT NOT NULL,
    correct_answer TEXT NOT NULL,
    options_json TEXT NOT NULL,
    selected_answer VARCHAR(80),
    is_correct BOOLEAN,
    answered_at TIMESTAMPTZ,
    order_index INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_vocabulary_quiz_questions_type CHECK (question_type IN ('WORD_TO_MEANING', 'MEANING_TO_WORD')),
    CONSTRAINT ck_vocabulary_quiz_questions_order CHECK (order_index > 0),
    CONSTRAINT uq_vocabulary_quiz_questions_session_vocab UNIQUE (session_id, vocabulary_id),
    CONSTRAINT uq_vocabulary_quiz_questions_session_order UNIQUE (session_id, order_index)
);

CREATE INDEX IF NOT EXISTS idx_vocabulary_quiz_questions_session_order
    ON vocabulary_quiz_questions(session_id, order_index);

ALTER TABLE study_activities DROP CONSTRAINT IF EXISTS ck_study_activities_type;
ALTER TABLE study_activities ADD CONSTRAINT ck_study_activities_type CHECK (activity_type IN (
    'VOCABULARY_VIEWED',
    'VOCABULARY_SESSION_STARTED',
    'VOCABULARY_SESSION_COMPLETED',
    'VOCABULARY_BOOKMARKED',
    'VOCABULARY_UNBOOKMARKED',
    'VOCABULARY_LEARNED',
    'VOCABULARY_REVIEWED',
    'VOCABULARY_QUIZ_STARTED',
    'VOCABULARY_QUIZ_SUBMITTED',
    'VOCABULARY_QUIZ_RETRY_STARTED',
    'GRAMMAR_LESSON_COMPLETED',
    'LISTENING_SUBMITTED',
    'READING_SUBMITTED',
    'QUIZ_SUBMITTED',
    'PROGRESS_VIEWED',
    'PREFERENCES_UPDATED'
));

ALTER TABLE learning_point_events DROP CONSTRAINT IF EXISTS ck_learning_point_source_type;
ALTER TABLE learning_point_events ADD CONSTRAINT ck_learning_point_source_type CHECK (source_type IN (
    'VOCABULARY_SESSION',
    'VOCABULARY_CARD',
    'VOCABULARY_QUIZ_SESSION',
    'VOCABULARY_QUIZ_ANSWER',
    'GRAMMAR_LESSON',
    'LISTENING_PRACTICE',
    'READING_PRACTICE',
    'QUIZ_ATTEMPT',
    'STREAK_BONUS'
));

ALTER TABLE learning_point_events DROP CONSTRAINT IF EXISTS ck_learning_point_activity_type;
ALTER TABLE learning_point_events ADD CONSTRAINT ck_learning_point_activity_type CHECK (activity_type IN (
    'COMPLETE_VOCABULARY_SESSION',
    'ANSWER_VOCABULARY_CARD',
    'COMPLETE_VOCABULARY_QUIZ',
    'ANSWER_VOCABULARY_QUIZ_CORRECT',
    'COMPLETE_GRAMMAR_LESSON',
    'SUBMIT_LISTENING',
    'SUBMIT_READING',
    'SUBMIT_QUIZ',
    'DAILY_STREAK_BONUS'
));

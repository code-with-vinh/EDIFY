CREATE TABLE IF NOT EXISTS friendships (
    id BIGSERIAL PRIMARY KEY,
    requester_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    receiver_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    participant_low_id UUID NOT NULL,
    participant_high_id UUID NOT NULL,
    status VARCHAR(30) NOT NULL,
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    responded_at TIMESTAMPTZ,
    removed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_friendships_status CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'CANCELLED', 'REMOVED')),
    CONSTRAINT ck_friendships_not_self CHECK (requester_id <> receiver_id),
    CONSTRAINT ck_friendships_ordered_pair CHECK (participant_low_id < participant_high_id)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_friendships_active_pair
    ON friendships(participant_low_id, participant_high_id)
    WHERE status IN ('PENDING', 'ACCEPTED');

CREATE INDEX IF NOT EXISTS idx_friendships_requester_status ON friendships(requester_id, status, requested_at DESC);
CREATE INDEX IF NOT EXISTS idx_friendships_receiver_status ON friendships(receiver_id, status, requested_at DESC);
CREATE INDEX IF NOT EXISTS idx_friendships_participant_status ON friendships(participant_low_id, participant_high_id, status);

CREATE TABLE IF NOT EXISTS learning_point_events (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    source_type VARCHAR(50) NOT NULL,
    source_id BIGINT,
    activity_type VARCHAR(60) NOT NULL,
    points INTEGER NOT NULL,
    score NUMERIC(6, 2),
    event_date DATE NOT NULL,
    event_week DATE NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    metadata_json TEXT,
    deduplication_key VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_learning_point_source_type CHECK (source_type IN (
        'VOCABULARY_SESSION',
        'VOCABULARY_CARD',
        'GRAMMAR_LESSON',
        'LISTENING_PRACTICE',
        'READING_PRACTICE',
        'QUIZ_ATTEMPT',
        'STREAK_BONUS'
    )),
    CONSTRAINT ck_learning_point_activity_type CHECK (activity_type IN (
        'COMPLETE_VOCABULARY_SESSION',
        'ANSWER_VOCABULARY_CARD',
        'COMPLETE_GRAMMAR_LESSON',
        'SUBMIT_LISTENING',
        'SUBMIT_READING',
        'SUBMIT_QUIZ',
        'DAILY_STREAK_BONUS'
    )),
    CONSTRAINT ck_learning_point_points CHECK (points >= 0),
    CONSTRAINT ck_learning_point_score CHECK (score IS NULL OR (score >= 0 AND score <= 100))
);

CREATE INDEX IF NOT EXISTS idx_learning_point_events_date ON learning_point_events(event_date, points DESC, occurred_at ASC);
CREATE INDEX IF NOT EXISTS idx_learning_point_events_week ON learning_point_events(event_week, points DESC, occurred_at ASC);
CREATE INDEX IF NOT EXISTS idx_learning_point_events_user_date ON learning_point_events(user_id, event_date);
CREATE INDEX IF NOT EXISTS idx_learning_point_events_user_week ON learning_point_events(user_id, event_week);

CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) NOT NULL,
    password_hash TEXT,
    auth_provider VARCHAR(40) NOT NULL DEFAULT 'LOCAL',
    role VARCHAR(30) NOT NULL DEFAULT 'LEARNER',
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    email_verified_at TIMESTAMPTZ,
    last_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_role CHECK (role IN ('LEARNER', 'ADMIN', 'CONTENT_EDITOR')),
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED', 'DELETED')),
    CONSTRAINT ck_users_auth_provider CHECK (auth_provider IN ('LOCAL', 'GOOGLE', 'FACEBOOK'))
);

CREATE TABLE learning_paths (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(60) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    path_type VARCHAR(40) NOT NULL DEFAULT 'GENERAL_ENGLISH',
    level VARCHAR(40),
    access_level VARCHAR(30) NOT NULL DEFAULT 'FREE',
    sort_order INTEGER NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_learning_paths_code UNIQUE (code),
    CONSTRAINT ck_learning_paths_type CHECK (
        path_type IN ('GENERAL_ENGLISH', 'COMMUNICATION', 'GRAMMAR', 'VOCABULARY', 'EXAM_PREP')
    ),
    CONSTRAINT ck_learning_paths_access CHECK (access_level IN ('FREE', 'PREMIUM'))
);

CREATE TABLE user_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    display_name VARCHAR(120) NOT NULL,
    avatar_url TEXT,
    phone_number VARCHAR(40),
    birth_date DATE,
    country_code CHAR(2) DEFAULT 'VN',
    native_language VARCHAR(20) DEFAULT 'vi',
    target_cefr_level VARCHAR(10),
    target_learning_path_id BIGINT REFERENCES learning_paths(id) ON DELETE SET NULL,
    current_level VARCHAR(40),
    learning_goal TEXT,
    daily_goal_minutes INTEGER NOT NULL DEFAULT 20,
    timezone VARCHAR(80) NOT NULL DEFAULT 'Asia/Ho_Chi_Minh',
    onboarding_completed BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_profile_target_cefr CHECK (
        target_cefr_level IS NULL OR target_cefr_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')
    ),
    CONSTRAINT ck_profile_daily_goal CHECK (daily_goal_minutes BETWEEN 5 AND 240)
);

CREATE TABLE user_learning_path_enrollments (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    learning_path_id BIGINT NOT NULL REFERENCES learning_paths(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    progress_percent INTEGER NOT NULL DEFAULT 0,
    enrolled_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    CONSTRAINT uq_user_learning_path UNIQUE (user_id, learning_path_id),
    CONSTRAINT ck_user_learning_path_status CHECK (status IN ('ACTIVE', 'PAUSED', 'COMPLETED')),
    CONSTRAINT ck_user_learning_path_progress CHECK (progress_percent BETWEEN 0 AND 100)
);

CREATE TABLE subscription_plans (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(60) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    price_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    currency CHAR(3) NOT NULL DEFAULT 'VND',
    billing_period VARCHAR(30) NOT NULL DEFAULT 'MONTHLY',
    premium_level VARCHAR(30) NOT NULL DEFAULT 'FREE',
    features JSONB NOT NULL DEFAULT '{}'::jsonb,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_subscription_plans_code UNIQUE (code),
    CONSTRAINT ck_subscription_plans_period CHECK (billing_period IN ('FREE', 'MONTHLY', 'YEARLY', 'LIFETIME')),
    CONSTRAINT ck_subscription_plans_level CHECK (premium_level IN ('FREE', 'PREMIUM'))
);

CREATE TABLE user_subscriptions (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    plan_id BIGINT NOT NULL REFERENCES subscription_plans(id),
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    provider VARCHAR(40) NOT NULL DEFAULT 'MANUAL',
    provider_subscription_id VARCHAR(180),
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    current_period_start TIMESTAMPTZ,
    current_period_end TIMESTAMPTZ,
    cancel_at_period_end BOOLEAN NOT NULL DEFAULT FALSE,
    canceled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_user_subscriptions_status CHECK (
        status IN ('TRIALING', 'ACTIVE', 'PAST_DUE', 'CANCELED', 'EXPIRED')
    ),
    CONSTRAINT ck_user_subscriptions_provider CHECK (provider IN ('MANUAL', 'STRIPE', 'MOMO', 'VNPAY'))
);

CREATE UNIQUE INDEX uq_user_current_paid_subscription
    ON user_subscriptions(user_id)
    WHERE status IN ('TRIALING', 'ACTIVE', 'PAST_DUE');

CREATE TABLE payment_transactions (
    id BIGSERIAL PRIMARY KEY,
    user_subscription_id BIGINT REFERENCES user_subscriptions(id) ON DELETE SET NULL,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    provider VARCHAR(40) NOT NULL,
    provider_payment_id VARCHAR(180),
    amount NUMERIC(12, 2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'VND',
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    paid_at TIMESTAMPTZ,
    raw_payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_payment_transactions_status CHECK (status IN ('PENDING', 'PAID', 'FAILED', 'REFUNDED')),
    CONSTRAINT ck_payment_transactions_amount CHECK (amount >= 0)
);

CREATE TABLE knowledge_categories (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    slug VARCHAR(140) NOT NULL,
    description TEXT,
    sort_order INTEGER NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_knowledge_categories_slug UNIQUE (slug)
);

CREATE TABLE knowledge_contents (
    id BIGSERIAL PRIMARY KEY,
    category_id BIGINT REFERENCES knowledge_categories(id) ON DELETE SET NULL,
    author_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    title VARCHAR(180) NOT NULL,
    slug VARCHAR(220) NOT NULL,
    summary TEXT,
    body_markdown TEXT NOT NULL,
    content_type VARCHAR(40) NOT NULL DEFAULT 'LESSON',
    skill VARCHAR(30),
    level VARCHAR(40),
    access_level VARCHAR(30) NOT NULL DEFAULT 'FREE',
    estimated_minutes INTEGER NOT NULL DEFAULT 5,
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_knowledge_contents_slug UNIQUE (slug),
    CONSTRAINT ck_knowledge_contents_type CHECK (content_type IN ('LESSON', 'GRAMMAR', 'STRATEGY', 'TIPS', 'EXPLANATION')),
    CONSTRAINT ck_knowledge_contents_skill CHECK (skill IS NULL OR skill IN ('VOCABULARY', 'READING', 'LISTENING', 'GENERAL')),
    CONSTRAINT ck_knowledge_contents_access CHECK (access_level IN ('FREE', 'PREMIUM')),
    CONSTRAINT ck_knowledge_contents_estimated_minutes CHECK (estimated_minutes BETWEEN 1 AND 240)
);

CREATE TABLE content_tags (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    slug VARCHAR(100) NOT NULL,
    CONSTRAINT uq_content_tags_slug UNIQUE (slug)
);

CREATE TABLE knowledge_content_tags (
    content_id BIGINT NOT NULL REFERENCES knowledge_contents(id) ON DELETE CASCADE,
    tag_id BIGINT NOT NULL REFERENCES content_tags(id) ON DELETE CASCADE,
    PRIMARY KEY (content_id, tag_id)
);

CREATE TABLE study_sessions (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    activity_type VARCHAR(40) NOT NULL,
    skill VARCHAR(30),
    source_type VARCHAR(40),
    source_id BIGINT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ended_at TIMESTAMPTZ,
    duration_seconds INTEGER,
    device_type VARCHAR(40),
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    CONSTRAINT ck_study_sessions_activity CHECK (
        activity_type IN ('VOCABULARY_REVIEW', 'QUESTION_PRACTICE', 'KNOWLEDGE_READ', 'MIXED')
    ),
    CONSTRAINT ck_study_sessions_skill CHECK (skill IS NULL OR skill IN ('VOCABULARY', 'READING', 'LISTENING', 'GENERAL')),
    CONSTRAINT ck_study_sessions_duration CHECK (duration_seconds IS NULL OR duration_seconds >= 0),
    CONSTRAINT ck_study_sessions_time CHECK (ended_at IS NULL OR ended_at >= started_at)
);

CREATE TABLE learning_events (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    session_id BIGINT REFERENCES study_sessions(id) ON DELETE SET NULL,
    event_type VARCHAR(50) NOT NULL,
    target_type VARCHAR(50) NOT NULL,
    target_id BIGINT,
    event_payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_learning_events_type CHECK (
        event_type IN (
            'SESSION_STARTED',
            'SESSION_FINISHED',
            'VOCAB_VIEWED',
            'VOCAB_REVIEWED',
            'QUESTION_ANSWERED',
            'CONTENT_VIEWED',
            'CONTENT_COMPLETED'
        )
    ),
    CONSTRAINT ck_learning_events_target CHECK (
        target_type IN ('VOCABULARY_TERM', 'PRACTICE_QUESTION', 'KNOWLEDGE_CONTENT', 'STUDY_SESSION')
    )
);

CREATE TABLE vocabulary_reviews (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    vocabulary_term_id BIGINT NOT NULL REFERENCES vocabulary_terms(id) ON DELETE CASCADE,
    session_id BIGINT REFERENCES study_sessions(id) ON DELETE SET NULL,
    review_status VARCHAR(30) NOT NULL DEFAULT 'LEARNING',
    familiarity_score INTEGER NOT NULL DEFAULT 0,
    review_count INTEGER NOT NULL DEFAULT 0,
    correct_count INTEGER NOT NULL DEFAULT 0,
    last_reviewed_at TIMESTAMPTZ,
    next_review_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_vocabulary_reviews_user_term UNIQUE (user_id, vocabulary_term_id),
    CONSTRAINT ck_vocabulary_reviews_status CHECK (review_status IN ('NEW', 'LEARNING', 'REVIEWING', 'MASTERED')),
    CONSTRAINT ck_vocabulary_reviews_familiarity CHECK (familiarity_score BETWEEN 0 AND 5),
    CONSTRAINT ck_vocabulary_reviews_counts CHECK (review_count >= 0 AND correct_count >= 0 AND correct_count <= review_count)
);

CREATE TABLE question_attempts (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    question_id BIGINT NOT NULL REFERENCES practice_questions(id) ON DELETE CASCADE,
    session_id BIGINT REFERENCES study_sessions(id) ON DELETE SET NULL,
    selected_option_key VARCHAR(4),
    is_correct BOOLEAN NOT NULL,
    time_spent_seconds INTEGER,
    attempted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    explanation_viewed BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT ck_question_attempts_time CHECK (time_spent_seconds IS NULL OR time_spent_seconds >= 0)
);

CREATE TABLE content_progress (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content_id BIGINT NOT NULL REFERENCES knowledge_contents(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL DEFAULT 'NOT_STARTED',
    progress_percent INTEGER NOT NULL DEFAULT 0,
    last_viewed_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    CONSTRAINT uq_content_progress_user_content UNIQUE (user_id, content_id),
    CONSTRAINT ck_content_progress_status CHECK (status IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
    CONSTRAINT ck_content_progress_percent CHECK (progress_percent BETWEEN 0 AND 100)
);

CREATE TABLE user_daily_stats (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    stat_date DATE NOT NULL,
    study_minutes INTEGER NOT NULL DEFAULT 0,
    vocabulary_reviewed_count INTEGER NOT NULL DEFAULT 0,
    question_attempt_count INTEGER NOT NULL DEFAULT 0,
    question_correct_count INTEGER NOT NULL DEFAULT 0,
    content_completed_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, stat_date),
    CONSTRAINT ck_user_daily_stats_non_negative CHECK (
        study_minutes >= 0
        AND vocabulary_reviewed_count >= 0
        AND question_attempt_count >= 0
        AND question_correct_count >= 0
        AND content_completed_count >= 0
        AND question_correct_count <= question_attempt_count
    )
);

CREATE INDEX idx_users_status ON users(status);
CREATE INDEX idx_user_subscriptions_user_status ON user_subscriptions(user_id, status);
CREATE INDEX idx_payment_transactions_user_created ON payment_transactions(user_id, created_at DESC);
CREATE INDEX idx_knowledge_contents_category ON knowledge_contents(category_id);
CREATE INDEX idx_knowledge_contents_access ON knowledge_contents(access_level);
CREATE INDEX idx_study_sessions_user_started ON study_sessions(user_id, started_at DESC);
CREATE INDEX idx_learning_events_user_occurred ON learning_events(user_id, occurred_at DESC);
CREATE INDEX idx_question_attempts_user_attempted ON question_attempts(user_id, attempted_at DESC);
CREATE INDEX idx_question_attempts_question ON question_attempts(question_id);
CREATE INDEX idx_vocabulary_reviews_due ON vocabulary_reviews(user_id, next_review_at);
CREATE INDEX idx_content_progress_user_status ON content_progress(user_id, status);

INSERT INTO subscription_plans (code, name, description, price_amount, currency, billing_period, premium_level, features)
VALUES
('FREE', 'Free', 'Basic English vocabulary, short reading/listening practice, and free lessons.', 0, 'VND', 'FREE', 'FREE',
 '{"dailyQuestionLimit": 10, "knowledgeAccess": "free", "learningPaths": ["general-english-foundation"]}'::jsonb),
('PREMIUM_MONTHLY', 'Premium Monthly', 'Unlimited practice, premium lessons, extra learning paths, and progress analytics.', 99000, 'VND', 'MONTHLY', 'PREMIUM',
 '{"dailyQuestionLimit": null, "knowledgeAccess": "all", "advancedAnalytics": true, "learningPaths": "all"}'::jsonb);

INSERT INTO learning_paths (code, name, description, path_type, level, access_level, sort_order)
VALUES
('general-english-foundation', 'General English Foundation', 'Build core vocabulary, grammar, reading, and listening habits.', 'GENERAL_ENGLISH', 'A1-A2', 'FREE', 10),
('daily-communication', 'Daily Communication', 'Practice common English used in school, work, travel, and daily situations.', 'COMMUNICATION', 'A2-B1', 'FREE', 20),
('grammar-builder', 'Grammar Builder', 'Strengthen sentence patterns and grammar foundations.', 'GRAMMAR', 'A1-B1', 'FREE', 30),
('toeic-starter', 'TOEIC Starter', 'Optional exam-prep path for learners who want TOEIC-style practice.', 'EXAM_PREP', 'A2-B1', 'PREMIUM', 40);

INSERT INTO knowledge_categories (name, slug, description, sort_order)
VALUES
('Learning Strategy', 'learning-strategy', 'Study methods and practical guidance for English learners.', 10),
('Grammar Foundation', 'grammar-foundation', 'Core grammar explanations for English reading and writing.', 20),
('Listening Skills', 'listening-skills', 'Listening tactics for short conversations and responses.', 30),
('Exam Preparation', 'exam-preparation', 'Optional exam-prep content such as TOEIC-oriented strategies.', 40);

INSERT INTO content_tags (name, slug)
VALUES
('Listening Response', 'listening-response'),
('Reading', 'reading'),
('Vocabulary', 'vocabulary'),
('Premium', 'premium');

INSERT INTO knowledge_contents (
    category_id,
    title,
    slug,
    summary,
    body_markdown,
    content_type,
    skill,
    level,
    access_level,
    estimated_minutes,
    published_at
)
VALUES
(
    (SELECT id FROM knowledge_categories WHERE slug = 'listening-skills'),
    'How to answer short listening responses',
    'how-to-answer-short-listening-responses',
    'A short strategy lesson for question-response listening items in daily English and exams.',
    'Focus on the question word first, then eliminate answers with mismatched time, place, or intent.',
    'STRATEGY',
    'LISTENING',
    'Beginner',
    'FREE',
    5,
    now()
),
(
    (SELECT id FROM knowledge_categories WHERE slug = 'grammar-foundation'),
    'Reading notices quickly',
    'reading-notices-quickly',
    'A practical method for short English notices.',
    'Read the purpose, deadline, and required action before checking the answer choices.',
    'LESSON',
    'READING',
    'Beginner',
    'PREMIUM',
    8,
    now()
);

INSERT INTO knowledge_content_tags (content_id, tag_id)
SELECT kc.id, ct.id
FROM knowledge_contents kc
JOIN content_tags ct ON ct.slug IN ('listening-response')
WHERE kc.slug = 'how-to-answer-short-listening-responses';

INSERT INTO knowledge_content_tags (content_id, tag_id)
SELECT kc.id, ct.id
FROM knowledge_contents kc
JOIN content_tags ct ON ct.slug IN ('reading', 'premium')
WHERE kc.slug = 'reading-notices-quickly';

CREATE TABLE learning_path_items (
    id BIGSERIAL PRIMARY KEY,
    learning_path_id BIGINT NOT NULL REFERENCES learning_paths(id) ON DELETE CASCADE,
    item_type VARCHAR(40) NOT NULL,
    item_id BIGINT NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    is_required BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_learning_path_item UNIQUE (learning_path_id, item_type, item_id),
    CONSTRAINT ck_learning_path_items_type CHECK (
        item_type IN ('VOCABULARY_TERM', 'PRACTICE_QUESTION', 'KNOWLEDGE_CONTENT')
    )
);

CREATE INDEX idx_learning_paths_type ON learning_paths(path_type);
CREATE INDEX idx_learning_path_items_path ON learning_path_items(learning_path_id, sort_order);
CREATE INDEX idx_user_learning_path_enrollments_user ON user_learning_path_enrollments(user_id, status);

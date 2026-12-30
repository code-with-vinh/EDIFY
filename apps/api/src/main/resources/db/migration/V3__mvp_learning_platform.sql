CREATE TABLE IF NOT EXISTS roles (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL
);

INSERT INTO roles (code, name)
VALUES
('STUDENT', 'Student'),
('STAFF', 'Staff'),
('ADMIN', 'Admin')
ON CONFLICT (code) DO NOTHING;

ALTER TABLE users DROP CONSTRAINT IF EXISTS ck_users_role;
ALTER TABLE users
    ADD CONSTRAINT ck_users_role CHECK (role IN ('STUDENT', 'STAFF', 'ADMIN', 'LEARNER', 'CONTENT_EDITOR'));

ALTER TABLE users ADD COLUMN IF NOT EXISTS username VARCHAR(50);
UPDATE users
SET username = split_part(email, '@', 1)
WHERE username IS NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_users_username ON users(username);

CREATE TABLE IF NOT EXISTS user_roles (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
JOIN roles r ON r.code = CASE
    WHEN u.role = 'LEARNER' THEN 'STUDENT'
    WHEN u.role = 'CONTENT_EDITOR' THEN 'STAFF'
    ELSE u.role
END
ON CONFLICT DO NOTHING;

ALTER TABLE vocabulary_terms ADD COLUMN IF NOT EXISTS lesson_title VARCHAR(180) NOT NULL DEFAULT 'Vocabulary Lesson';
ALTER TABLE vocabulary_terms ADD COLUMN IF NOT EXISTS publish_status VARCHAR(30) NOT NULL DEFAULT 'PUBLISHED';
ALTER TABLE vocabulary_terms ADD COLUMN IF NOT EXISTS sort_order INTEGER NOT NULL DEFAULT 0;
ALTER TABLE vocabulary_terms ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now();

CREATE TABLE IF NOT EXISTS grammar_lessons (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    level VARCHAR(40) NOT NULL,
    topic VARCHAR(100) NOT NULL,
    explanation_blocks JSONB NOT NULL DEFAULT '[]'::jsonb,
    examples JSONB NOT NULL DEFAULT '[]'::jsonb,
    publish_status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    updated_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_grammar_lessons_status CHECK (publish_status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED'))
);

CREATE TABLE IF NOT EXISTS listening_lessons (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    level VARCHAR(40) NOT NULL,
    topic VARCHAR(100) NOT NULL,
    audio_url TEXT,
    transcript TEXT NOT NULL DEFAULT '',
    content_blocks JSONB NOT NULL DEFAULT '[]'::jsonb,
    publish_status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    updated_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_listening_lessons_status CHECK (publish_status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED'))
);

CREATE TABLE IF NOT EXISTS reading_lessons (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    level VARCHAR(40) NOT NULL,
    topic VARCHAR(100) NOT NULL,
    passage_content TEXT NOT NULL,
    content_blocks JSONB NOT NULL DEFAULT '[]'::jsonb,
    publish_status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    updated_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_reading_lessons_status CHECK (publish_status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED'))
);

CREATE TABLE IF NOT EXISTS quizzes (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    skill VARCHAR(30) NOT NULL DEFAULT 'GENERAL',
    topic VARCHAR(100),
    level VARCHAR(40),
    description TEXT,
    publish_status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    updated_by_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_quizzes_skill CHECK (skill IN ('VOCABULARY', 'GRAMMAR', 'LISTENING', 'READING', 'GENERAL')),
    CONSTRAINT ck_quizzes_status CHECK (publish_status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED'))
);

CREATE TABLE IF NOT EXISTS questions (
    id BIGSERIAL PRIMARY KEY,
    owner_type VARCHAR(40) NOT NULL,
    owner_id BIGINT NOT NULL,
    prompt TEXT NOT NULL,
    skill VARCHAR(30) NOT NULL DEFAULT 'GENERAL',
    topic VARCHAR(100),
    sort_order INTEGER NOT NULL DEFAULT 0,
    explanation TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_questions_owner_type CHECK (owner_type IN ('GRAMMAR_LESSON', 'LISTENING_LESSON', 'READING_LESSON', 'QUIZ')),
    CONSTRAINT ck_questions_skill CHECK (skill IN ('VOCABULARY', 'GRAMMAR', 'LISTENING', 'READING', 'GENERAL'))
);

CREATE TABLE IF NOT EXISTS answer_options (
    id BIGSERIAL PRIMARY KEY,
    question_id BIGINT NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    label VARCHAR(4) NOT NULL,
    text TEXT NOT NULL,
    is_correct BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT uq_answer_options_label UNIQUE (question_id, label)
);

CREATE TABLE IF NOT EXISTS quiz_attempts (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    activity_type VARCHAR(30) NOT NULL,
    activity_id BIGINT NOT NULL,
    selected_answers JSONB NOT NULL DEFAULT '{}'::jsonb,
    correctness JSONB NOT NULL DEFAULT '{}'::jsonb,
    total_questions INTEGER NOT NULL,
    correct_answers INTEGER NOT NULL,
    score_percent NUMERIC(5, 2) NOT NULL,
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_quiz_attempts_activity CHECK (activity_type IN ('QUIZ', 'LISTENING', 'READING')),
    CONSTRAINT ck_quiz_attempts_counts CHECK (
        total_questions > 0
        AND correct_answers >= 0
        AND correct_answers <= total_questions
        AND score_percent BETWEEN 0 AND 100
    )
);

CREATE TABLE IF NOT EXISTS user_progress (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    module_type VARCHAR(30) NOT NULL,
    learned_vocabulary_count INTEGER NOT NULL DEFAULT 0,
    completed_lesson_count INTEGER NOT NULL DEFAULT 0,
    total_published_lesson_count INTEGER NOT NULL DEFAULT 0,
    module_completion_percent NUMERIC(5, 2) NOT NULL DEFAULT 0,
    last_activity_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_user_progress_module UNIQUE (user_id, module_type),
    CONSTRAINT ck_user_progress_module CHECK (module_type IN ('VOCABULARY', 'GRAMMAR', 'LISTENING', 'READING', 'QUIZ')),
    CONSTRAINT ck_user_progress_counts CHECK (
        learned_vocabulary_count >= 0
        AND completed_lesson_count >= 0
        AND total_published_lesson_count >= 0
        AND module_completion_percent BETWEEN 0 AND 100
    )
);

CREATE TABLE IF NOT EXISTS lesson_completions (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    module_type VARCHAR(30) NOT NULL,
    lesson_id BIGINT NOT NULL,
    completed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_lesson_completion UNIQUE (user_id, module_type, lesson_id),
    CONSTRAINT ck_lesson_completion_module CHECK (module_type IN ('GRAMMAR', 'LISTENING', 'READING'))
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_answer_options_one_correct
    ON answer_options(question_id)
    WHERE is_correct;

CREATE INDEX IF NOT EXISTS idx_vocabulary_terms_published ON vocabulary_terms(publish_status, topic, level);
CREATE INDEX IF NOT EXISTS idx_grammar_lessons_published ON grammar_lessons(publish_status, topic, level);
CREATE INDEX IF NOT EXISTS idx_listening_lessons_published ON listening_lessons(publish_status, topic, level);
CREATE INDEX IF NOT EXISTS idx_reading_lessons_published ON reading_lessons(publish_status, topic, level);
CREATE INDEX IF NOT EXISTS idx_quizzes_published ON quizzes(publish_status, skill, topic);
CREATE INDEX IF NOT EXISTS idx_questions_owner ON questions(owner_type, owner_id, sort_order);
CREATE INDEX IF NOT EXISTS idx_quiz_attempts_user_submitted ON quiz_attempts(user_id, submitted_at DESC);
CREATE INDEX IF NOT EXISTS idx_lesson_completions_user ON lesson_completions(user_id, module_type);

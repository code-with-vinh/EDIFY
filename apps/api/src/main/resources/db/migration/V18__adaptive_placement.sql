ALTER TABLE learner_preferences DROP CONSTRAINT IF EXISTS ck_learner_preferences_level;
ALTER TABLE learner_preferences ADD CONSTRAINT ck_learner_preferences_level
    CHECK (level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2'));

CREATE TABLE placement_passages (
    id VARCHAR(50) PRIMARY KEY,
    cefr_level VARCHAR(5) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    source VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_placement_passage_level CHECK (cefr_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2'))
);

CREATE TABLE placement_audios (
    id VARCHAR(50) PRIMARY KEY,
    cefr_level VARCHAR(5) NOT NULL,
    title VARCHAR(255) NOT NULL,
    audio_url TEXT NOT NULL,
    transcript TEXT NOT NULL,
    source VARCHAR(255),
    credit TEXT,
    duration_sec INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_placement_audio_level CHECK (cefr_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    CONSTRAINT ck_placement_audio_duration CHECK (duration_sec > 0)
);

CREATE TABLE placement_questions (
    id VARCHAR(50) PRIMARY KEY,
    skill VARCHAR(30) NOT NULL,
    cefr_level VARCHAR(5) NOT NULL,
    question_type VARCHAR(30) NOT NULL,
    passage_id VARCHAR(50) REFERENCES placement_passages(id) ON DELETE RESTRICT,
    audio_id VARCHAR(50) REFERENCES placement_audios(id) ON DELETE RESTRICT,
    question_text TEXT NOT NULL,
    options_json JSONB NOT NULL,
    answer_text TEXT NOT NULL,
    explanation TEXT NOT NULL,
    difficulty SMALLINT NOT NULL,
    tags_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    estimated_time_sec INTEGER NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_placement_question_skill CHECK (skill IN ('VOCABULARY', 'GRAMMAR', 'READING', 'LISTENING')),
    CONSTRAINT ck_placement_question_level CHECK (cefr_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    CONSTRAINT ck_placement_question_type CHECK (question_type IN ('MULTIPLE_CHOICE', 'CLOZE', 'READING_MCQ', 'LISTENING_MCQ')),
    CONSTRAINT ck_placement_question_difficulty CHECK (difficulty BETWEEN 1 AND 6),
    CONSTRAINT ck_placement_question_time CHECK (estimated_time_sec > 0),
    CONSTRAINT ck_placement_question_status CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED')),
    CONSTRAINT ck_placement_question_resource CHECK (
        (skill = 'READING' AND passage_id IS NOT NULL AND audio_id IS NULL)
        OR (skill = 'LISTENING' AND audio_id IS NOT NULL AND passage_id IS NULL)
        OR (skill IN ('VOCABULARY', 'GRAMMAR') AND passage_id IS NULL AND audio_id IS NULL)
    )
);

CREATE INDEX idx_placement_question_selection
    ON placement_questions(skill, cefr_level, status, id);

CREATE TABLE placement_sessions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(20) NOT NULL,
    current_skill VARCHAR(30),
    rule_version VARCHAR(30) NOT NULL,
    self_estimated_level VARCHAR(5),
    overall_level VARCHAR(5),
    confidence NUMERIC(5,4),
    weak_skills_json JSONB,
    recommended_path VARCHAR(80),
    next_game_area VARCHAR(80),
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    finished_at TIMESTAMPTZ,
    CONSTRAINT ck_placement_session_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'ABANDONED')),
    CONSTRAINT ck_placement_session_skill CHECK (current_skill IS NULL OR current_skill IN ('VOCABULARY', 'GRAMMAR', 'READING', 'LISTENING')),
    CONSTRAINT ck_placement_session_levels CHECK (
        (self_estimated_level IS NULL OR self_estimated_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2'))
        AND (overall_level IS NULL OR overall_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2'))
    ),
    CONSTRAINT ck_placement_session_confidence CHECK (confidence IS NULL OR (confidence >= 0 AND confidence <= 1))
);

CREATE UNIQUE INDEX uq_placement_one_active_session
    ON placement_sessions(user_id) WHERE status = 'IN_PROGRESS';
CREATE INDEX idx_placement_session_user_finished
    ON placement_sessions(user_id, finished_at DESC);

CREATE TABLE placement_skill_states (
    id BIGSERIAL PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES placement_sessions(id) ON DELETE CASCADE,
    skill VARCHAR(30) NOT NULL,
    current_level VARCHAR(5) NOT NULL,
    correct_streak INTEGER NOT NULL DEFAULT 0,
    wrong_streak INTEGER NOT NULL DEFAULT 0,
    question_count INTEGER NOT NULL DEFAULT 0,
    fast_answer_count INTEGER NOT NULL DEFAULT 0,
    score_by_level_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    final_level VARCHAR(5),
    confidence NUMERIC(5,4),
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_placement_skill_state UNIQUE (session_id, skill),
    CONSTRAINT ck_placement_skill_state_skill CHECK (skill IN ('VOCABULARY', 'GRAMMAR', 'READING', 'LISTENING')),
    CONSTRAINT ck_placement_skill_state_levels CHECK (
        current_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')
        AND (final_level IS NULL OR final_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2'))
    ),
    CONSTRAINT ck_placement_skill_counts CHECK (correct_streak >= 0 AND wrong_streak >= 0 AND question_count >= 0 AND fast_answer_count >= 0),
    CONSTRAINT ck_placement_skill_confidence CHECK (confidence IS NULL OR (confidence >= 0 AND confidence <= 1))
);

CREATE TABLE placement_answers (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES placement_sessions(id) ON DELETE CASCADE,
    question_id VARCHAR(50) NOT NULL REFERENCES placement_questions(id) ON DELETE RESTRICT,
    tested_level VARCHAR(5) NOT NULL,
    selected_answer TEXT NOT NULL,
    is_correct BOOLEAN NOT NULL,
    time_spent_ms INTEGER NOT NULL,
    suspicious_fast BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_placement_answer_session_question UNIQUE (session_id, question_id),
    CONSTRAINT ck_placement_answer_level CHECK (tested_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    CONSTRAINT ck_placement_answer_time CHECK (time_spent_ms >= 0 AND time_spent_ms <= 3600000)
);

CREATE INDEX idx_placement_answer_session_created
    ON placement_answers(session_id, created_at);

INSERT INTO placement_passages (id, cefr_level, title, content, source) VALUES
('PASS_A1_HOME', 'A1', 'A New Home', 'Mia lives in a small house with her mother and brother. Her room is blue, and a large tree grows beside the front door.', 'EDIFY original'),
('PASS_A2_CAFE', 'A2', 'The Station Cafe', 'Anna works in a small cafe near the station. She starts at eight and finishes at three. She enjoys meeting friendly travelers.', 'EDIFY original'),
('PASS_B1_STUDY', 'B1', 'Studying at Home', 'Many students struggle to study at home because phones and games interrupt their attention. Short focused sessions followed by brief breaks can improve concentration.', 'EDIFY original'),
('PASS_B2_REMOTE', 'B2', 'Remote Teams', 'Remote work offers flexibility, but successful teams still need clear expectations, regular check-ins, and trust. Without those habits, communication and team culture may weaken.', 'EDIFY original'),
('PASS_C1_TECH', 'C1', 'Technology and Access', 'Technological innovation is not inherently beneficial. Its social impact depends on implementation, access, and whether advantages are distributed widely rather than concentrated among a few groups.', 'EDIFY original'),
('PASS_C2_POLICY', 'C2', 'Policy and Trust', 'The policy failed not because it lacked ambition, but because its mechanisms were too vague to command institutional trust. Aspiration without operational clarity often produces resistance rather than reform.', 'EDIFY original');

INSERT INTO placement_audios (id, cefr_level, title, audio_url, transcript, source, credit, duration_sec) VALUES
('AUD_A1_BIKE', 'A1', 'Ben and His Bike', '/placement-audio/A1-bike.wav', 'Hello. My name is Ben. I am ten years old. I have a red bike. I ride it to school every morning.', 'EDIFY original', 'Generated from EDIFY original script', 18),
('AUD_A2_SHOP', 'A2', 'After Work Shopping', '/placement-audio/A2-shop.wav', 'Sarah is going to the supermarket after work. She needs milk, bread, and apples. She will cook dinner at seven.', 'EDIFY original', 'Generated from EDIFY original script', 28),
('AUD_B1_TRIP', 'B1', 'Weekend Trip', '/placement-audio/B1-trip.wav', 'Last weekend, Daniel visited a coastal town with two friends. Rain changed their hiking plan, so they explored a museum and tried local food instead.', 'EDIFY original', 'Generated from EDIFY original script', 45),
('AUD_B2_WORK', 'B2', 'Flexible Work', '/placement-audio/B2-work.wav', 'The speaker supports flexible work because it saves commuting time, but argues that teams should meet in person occasionally to solve difficult problems and maintain trust.', 'EDIFY original', 'Generated from EDIFY original script', 65),
('AUD_C1_CITY', 'C1', 'City Transport', '/placement-audio/C1-city.wav', 'The proposal appears environmentally ambitious, yet its success depends on affordable alternatives. Restricting cars without improving public transport could burden lower-income residents most.', 'EDIFY original', 'Generated from EDIFY original script', 92),
('AUD_C2_REFORM', 'C2', 'Institutional Reform', '/placement-audio/C2-reform.wav', 'Although the reform was praised for its vision, the speaker questions whether symbolic commitments can survive contact with institutions whose incentives remain fundamentally unchanged.', 'EDIFY original', 'Generated from EDIFY original script', 120);

WITH levels(level, difficulty) AS (
    VALUES ('A1',1),('A2',2),('B1',3),('B2',4),('C1',5),('C2',6)
), variants(n) AS (SELECT generate_series(1,5))
INSERT INTO placement_questions (
    id, skill, cefr_level, question_type, question_text, options_json, answer_text,
    explanation, difficulty, tags_json, estimated_time_sec, status)
SELECT
    'VOC_' || level || '_' || lpad(n::text, 3, '0'),
    'VOCABULARY', level, CASE WHEN n = 5 THEN 'CLOZE' ELSE 'MULTIPLE_CHOICE' END,
    CASE level
        WHEN 'A1' THEN 'Choose the word that means "ngoi nha".'
        WHEN 'A2' THEN 'Choose the best word: I usually _____ breakfast at seven.'
        WHEN 'B1' THEN 'Choose the phrase closest in meaning to "improve".'
        WHEN 'B2' THEN 'Choose the best meaning of "reliable".'
        WHEN 'C1' THEN 'Choose the closest meaning of "ambiguous".'
        ELSE 'Choose the closest meaning of "meticulous".' END || ' Version ' || n,
    CASE level
        WHEN 'A1' THEN '["house","water","chair","green"]'::jsonb
        WHEN 'A2' THEN '["have","do","make","take"]'::jsonb
        WHEN 'B1' THEN '["get better","get worse","remove","forget"]'::jsonb
        WHEN 'B2' THEN '["can be trusted","quick to change","hard to see","very expensive"]'::jsonb
        WHEN 'C1' THEN '["unclear or having more than one meaning","completely certain","highly emotional","extremely dangerous"]'::jsonb
        ELSE '["extremely careful and detailed","careless","temporary","angry"]'::jsonb END,
    CASE level WHEN 'A1' THEN 'house' WHEN 'A2' THEN 'have' WHEN 'B1' THEN 'get better' WHEN 'B2' THEN 'can be trusted' WHEN 'C1' THEN 'unclear or having more than one meaning' ELSE 'extremely careful and detailed' END,
    'This option matches the target vocabulary meaning or collocation.', difficulty,
    jsonb_build_array('vocabulary', lower(level), 'variant-' || n), 8 + difficulty, 'ACTIVE'
FROM levels CROSS JOIN variants;

WITH levels(level, difficulty) AS (
    VALUES ('A1',1),('A2',2),('B1',3),('B2',4),('C1',5),('C2',6)
), variants(n) AS (SELECT generate_series(1,5))
INSERT INTO placement_questions (
    id, skill, cefr_level, question_type, question_text, options_json, answer_text,
    explanation, difficulty, tags_json, estimated_time_sec, status)
SELECT
    'GRA_' || level || '_' || lpad(n::text, 3, '0'), 'GRAMMAR', level, 'MULTIPLE_CHOICE',
    CASE level
        WHEN 'A1' THEN 'Choose the correct sentence.'
        WHEN 'A2' THEN 'Yesterday, I _____ to school by bus.'
        WHEN 'B1' THEN 'If it rains tomorrow, we _____ at home.'
        WHEN 'B2' THEN 'If I had more time, I _____ a new language.'
        WHEN 'C1' THEN 'Had I known about the problem, I _____ you earlier.'
        ELSE 'Choose the most natural sentence with negative adverbial inversion.' END || ' Version ' || n,
    CASE level
        WHEN 'A1' THEN '["She is a student.","She are a student.","She be a student.","She am a student."]'::jsonb
        WHEN 'A2' THEN '["went","go","goes","going"]'::jsonb
        WHEN 'B1' THEN '["will stay","stay","stayed","would stay"]'::jsonb
        WHEN 'B2' THEN '["would learn","learn","will learn","learned"]'::jsonb
        WHEN 'C1' THEN '["would have contacted","would contact","contacted","had contacted"]'::jsonb
        ELSE '["Rarely have we seen such a change.","Rarely we have seen such a change.","Rarely have seen we such a change.","Rarely we seen have such a change."]'::jsonb END,
    CASE level WHEN 'A1' THEN 'She is a student.' WHEN 'A2' THEN 'went' WHEN 'B1' THEN 'will stay' WHEN 'B2' THEN 'would learn' WHEN 'C1' THEN 'would have contacted' ELSE 'Rarely have we seen such a change.' END,
    'The answer follows the grammar pattern expected at this CEFR level.', difficulty,
    jsonb_build_array('grammar', lower(level), 'variant-' || n), 10 + difficulty, 'ACTIVE'
FROM levels CROSS JOIN variants;

WITH resources(level, difficulty, passage_id, answer, options) AS (
    VALUES
    ('A1',1,'PASS_A1_HOME','blue','["blue","red","green","yellow"]'::jsonb),
    ('A2',2,'PASS_A2_CAFE','meeting friendly travelers','["meeting friendly travelers","working at night","earning a fortune","living at the station"]'::jsonb),
    ('B1',3,'PASS_B1_STUDY','phones and games interrupt attention','["phones and games interrupt attention","students lack books","breaks are forbidden","home is always quiet"]'::jsonb),
    ('B2',4,'PASS_B2_REMOTE','clear expectations, check-ins, and trust','["clear expectations, check-ins, and trust","no communication","daily travel","less flexibility"]'::jsonb),
    ('C1',5,'PASS_C1_TECH','implementation, access, and distribution','["implementation, access, and distribution","speed alone","advertising","technical novelty only"]'::jsonb),
    ('C2',6,'PASS_C2_POLICY','vague implementation mechanisms weakened trust','["vague implementation mechanisms weakened trust","it lacked ambition","it was inexpensive","the public never saw it"]'::jsonb)
), variants(n) AS (SELECT generate_series(1,5))
INSERT INTO placement_questions (
    id, skill, cefr_level, question_type, passage_id, question_text, options_json, answer_text,
    explanation, difficulty, tags_json, estimated_time_sec, status)
SELECT 'REA_' || level || '_' || lpad(n::text,3,'0'), 'READING', level, 'READING_MCQ', passage_id,
       'Which detail best matches the passage? Version ' || n, options, answer,
       'The selected detail is explicitly stated or supported by the passage.', difficulty,
       jsonb_build_array('reading', lower(level), 'detail', 'variant-' || n), 18 + difficulty * 3, 'ACTIVE'
FROM resources CROSS JOIN variants;

WITH resources(level, difficulty, audio_id, answer, options, duration) AS (
    VALUES
    ('A1',1,'AUD_A1_BIKE','red bike','["red bike","blue bus","green car","black train"]'::jsonb,18),
    ('A2',2,'AUD_A2_SHOP','milk, bread, and apples','["milk, bread, and apples","coffee and rice","books and pens","shoes and a bag"]'::jsonb,28),
    ('B1',3,'AUD_B1_TRIP','rain changed the hiking plan','["rain changed the hiking plan","the museum was closed","they missed a flight","their car broke down"]'::jsonb,45),
    ('B2',4,'AUD_B2_WORK','flexibility needs occasional in-person collaboration','["flexibility needs occasional in-person collaboration","remote work should end","commuting always builds trust","teams should never meet"]'::jsonb,65),
    ('C1',5,'AUD_C1_CITY','car limits need affordable transport alternatives','["car limits need affordable transport alternatives","all cars should be free","public transport is already perfect","income is unrelated"]'::jsonb,92),
    ('C2',6,'AUD_C2_REFORM','unchanged incentives may undermine symbolic reform','["unchanged incentives may undermine symbolic reform","the vision was too practical","institutions changed immediately","symbols guarantee success"]'::jsonb,120)
), variants(n) AS (SELECT generate_series(1,5))
INSERT INTO placement_questions (
    id, skill, cefr_level, question_type, audio_id, question_text, options_json, answer_text,
    explanation, difficulty, tags_json, estimated_time_sec, status)
SELECT 'LIS_' || level || '_' || lpad(n::text,3,'0'), 'LISTENING', level, 'LISTENING_MCQ', audio_id,
       'Which statement best matches the audio? Version ' || n, options, answer,
       'The answer reflects the main detail or inference in the audio.', difficulty,
       jsonb_build_array('listening', lower(level), 'main-detail', 'variant-' || n), duration + 2, 'ACTIVE'
FROM resources CROSS JOIN variants;

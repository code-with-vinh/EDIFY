-- The flashcard/quiz response contract now persists KNOWN/UNKNOWN as the canonical
-- values (see spec 006). The original V7 check constraints only permitted the legacy
-- ALREADY_KNOWN/NOT_KNOWN/EASY/HARD set, which blocked saving flashcard responses and
-- submitting vocabulary quizzes. Relax both constraints to accept the full value set
-- while keeping the legacy values valid for existing rows.

ALTER TABLE vocabulary_learning_session_items
    DROP CONSTRAINT IF EXISTS ck_vocabulary_session_item_response;

ALTER TABLE vocabulary_learning_session_items
    ADD CONSTRAINT ck_vocabulary_session_item_response
    CHECK (response IS NULL OR response IN ('KNOWN', 'UNKNOWN', 'ALREADY_KNOWN', 'NOT_KNOWN', 'EASY', 'HARD'));

ALTER TABLE vocabulary_review_states
    DROP CONSTRAINT IF EXISTS ck_vocabulary_review_states_response;

ALTER TABLE vocabulary_review_states
    ADD CONSTRAINT ck_vocabulary_review_states_response
    CHECK (last_response IS NULL OR last_response IN ('KNOWN', 'UNKNOWN', 'ALREADY_KNOWN', 'NOT_KNOWN', 'EASY', 'HARD'));

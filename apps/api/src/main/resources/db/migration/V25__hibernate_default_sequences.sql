CREATE SEQUENCE IF NOT EXISTS learning_point_events_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS user_progress_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS vocabulary_progress_seq START WITH 1 INCREMENT BY 50;

SELECT setval(
    'learning_point_events_seq',
    GREATEST((SELECT COALESCE(MAX(id), 0) FROM learning_point_events) + 1, 1),
    false
);

SELECT setval(
    'user_progress_seq',
    GREATEST((SELECT COALESCE(MAX(id), 0) FROM user_progress) + 1, 1),
    false
);

SELECT setval(
    'vocabulary_progress_seq',
    GREATEST((SELECT COALESCE(MAX(id), 0) FROM vocabulary_progress) + 1, 1),
    false
);

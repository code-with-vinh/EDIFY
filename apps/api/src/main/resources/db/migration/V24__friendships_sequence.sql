CREATE SEQUENCE IF NOT EXISTS friendships_seq START WITH 1 INCREMENT BY 50;

SELECT setval(
    'friendships_seq',
    GREATEST((SELECT COALESCE(MAX(id), 0) FROM friendships) + 1, 1),
    false
);

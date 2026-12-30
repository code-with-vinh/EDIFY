INSERT INTO grammar_lessons (title, level, topic, explanation_blocks, examples, publish_status, access_label)
SELECT
    'Present Simple for Daily Routines',
    'A1',
    'Daily life',
    '["Use the present simple for habits, routines, and facts.", "Add -s or -es for he, she, and it in affirmative sentences."]'::jsonb,
    '["I study English every evening.", "She walks to class on Mondays."]'::jsonb,
    'PUBLISHED',
    'FREE'
WHERE NOT EXISTS (
    SELECT 1 FROM grammar_lessons WHERE title = 'Present Simple for Daily Routines'
);

INSERT INTO grammar_lessons (title, level, topic, explanation_blocks, examples, publish_status, access_label)
SELECT
    'Past Simple Time Markers',
    'A2',
    'Tenses',
    '["Use the past simple for completed actions in the past.", "Common markers include yesterday, last week, and two days ago."]'::jsonb,
    '["They visited the museum yesterday.", "We finished the project last week."]'::jsonb,
    'PUBLISHED',
    'FREE'
WHERE NOT EXISTS (
    SELECT 1 FROM grammar_lessons WHERE title = 'Past Simple Time Markers'
);

INSERT INTO reading_lessons (title, level, topic, passage_content, content_blocks, publish_status, access_label)
SELECT
    'A Notice at the Library',
    'A1',
    'Public places',
    'The city library opens at 8:30 in the morning and closes at 6:00 in the evening. Students can borrow three books for two weeks. Please return books on time so other readers can use them.',
    '["Read the notice and identify opening hours, borrowing rules, and the main request."]'::jsonb,
    'PUBLISHED',
    'FREE'
WHERE NOT EXISTS (
    SELECT 1 FROM reading_lessons WHERE title = 'A Notice at the Library'
);

INSERT INTO reading_lessons (title, level, topic, passage_content, content_blocks, publish_status, access_label)
SELECT
    'Planning a Weekend Trip',
    'A2',
    'Travel',
    'Mina and her friends are planning a short weekend trip. They want to leave early on Saturday, visit a small beach town, and come back on Sunday afternoon. They are comparing train times and hotel prices before they book.',
    '["Focus on purpose, sequence, and key travel details."]'::jsonb,
    'PUBLISHED',
    'FREE'
WHERE NOT EXISTS (
    SELECT 1 FROM reading_lessons WHERE title = 'Planning a Weekend Trip'
);

INSERT INTO quizzes (title, skill, topic, level, description, publish_status, access_label)
SELECT
    'Daily English Check',
    'GENERAL',
    'Daily life',
    'A1',
    'A short quiz for routine vocabulary and grammar.',
    'PUBLISHED',
    'FREE'
WHERE NOT EXISTS (
    SELECT 1 FROM quizzes WHERE title = 'Daily English Check'
);

INSERT INTO quizzes (title, skill, topic, level, description, publish_status, access_label)
SELECT
    'Reading and Grammar Review',
    'GENERAL',
    'Review',
    'A2',
    'A quick review across reading details and simple tenses.',
    'PUBLISHED',
    'FREE'
WHERE NOT EXISTS (
    SELECT 1 FROM quizzes WHERE title = 'Reading and Grammar Review'
);

INSERT INTO questions (owner_type, owner_id, prompt, skill, topic, sort_order, explanation)
SELECT 'GRAMMAR_LESSON', lesson.id, 'Choose the correct sentence.', 'GRAMMAR', lesson.topic, 1, 'Present simple needs -s for third-person singular.'
FROM grammar_lessons lesson
WHERE lesson.title = 'Present Simple for Daily Routines'
  AND NOT EXISTS (
      SELECT 1 FROM questions q
      WHERE q.owner_type = 'GRAMMAR_LESSON'
        AND q.owner_id = lesson.id
        AND q.prompt = 'Choose the correct sentence.'
  );

INSERT INTO questions (owner_type, owner_id, prompt, skill, topic, sort_order, explanation)
SELECT 'READING_LESSON', lesson.id, 'How many books can students borrow?', 'READING', lesson.topic, 1, 'The notice says students can borrow three books.'
FROM reading_lessons lesson
WHERE lesson.title = 'A Notice at the Library'
  AND NOT EXISTS (
      SELECT 1 FROM questions q
      WHERE q.owner_type = 'READING_LESSON'
        AND q.owner_id = lesson.id
        AND q.prompt = 'How many books can students borrow?'
  );

INSERT INTO questions (owner_type, owner_id, prompt, skill, topic, sort_order, explanation)
SELECT 'QUIZ', quiz.id, 'Which sentence describes a routine?', 'GRAMMAR', quiz.topic, 1, 'Every day signals a repeated routine.'
FROM quizzes quiz
WHERE quiz.title = 'Daily English Check'
  AND NOT EXISTS (
      SELECT 1 FROM questions q
      WHERE q.owner_type = 'QUIZ'
        AND q.owner_id = quiz.id
        AND q.prompt = 'Which sentence describes a routine?'
  );

INSERT INTO questions (owner_type, owner_id, prompt, skill, topic, sort_order, explanation)
SELECT 'QUIZ', quiz.id, 'What did Mina compare before booking?', 'READING', quiz.topic, 1, 'The passage mentions train times and hotel prices.'
FROM quizzes quiz
WHERE quiz.title = 'Reading and Grammar Review'
  AND NOT EXISTS (
      SELECT 1 FROM questions q
      WHERE q.owner_type = 'QUIZ'
        AND q.owner_id = quiz.id
        AND q.prompt = 'What did Mina compare before booking?'
  );

INSERT INTO answer_options (question_id, label, text, is_correct, sort_order)
SELECT q.id, option_data.label, option_data.text, option_data.is_correct, option_data.sort_order
FROM questions q
JOIN grammar_lessons lesson ON lesson.id = q.owner_id AND q.owner_type = 'GRAMMAR_LESSON'
CROSS JOIN (
    VALUES
        ('A', 'She walk to class every day.', FALSE, 1),
        ('B', 'She walks to class every day.', TRUE, 2),
        ('C', 'She walking to class every day.', FALSE, 3)
) AS option_data(label, text, is_correct, sort_order)
WHERE lesson.title = 'Present Simple for Daily Routines'
  AND q.prompt = 'Choose the correct sentence.'
ON CONFLICT DO NOTHING;

INSERT INTO answer_options (question_id, label, text, is_correct, sort_order)
SELECT q.id, option_data.label, option_data.text, option_data.is_correct, option_data.sort_order
FROM questions q
JOIN reading_lessons lesson ON lesson.id = q.owner_id AND q.owner_type = 'READING_LESSON'
CROSS JOIN (
    VALUES
        ('A', 'Two books', FALSE, 1),
        ('B', 'Three books', TRUE, 2),
        ('C', 'Six books', FALSE, 3)
) AS option_data(label, text, is_correct, sort_order)
WHERE lesson.title = 'A Notice at the Library'
  AND q.prompt = 'How many books can students borrow?'
ON CONFLICT DO NOTHING;

INSERT INTO answer_options (question_id, label, text, is_correct, sort_order)
SELECT q.id, option_data.label, option_data.text, option_data.is_correct, option_data.sort_order
FROM questions q
JOIN quizzes quiz ON quiz.id = q.owner_id AND q.owner_type = 'QUIZ'
CROSS JOIN (
    VALUES
        ('A', 'I watch a lesson every morning.', TRUE, 1),
        ('B', 'I watched a lesson yesterday.', FALSE, 2),
        ('C', 'I am watching a lesson now.', FALSE, 3)
) AS option_data(label, text, is_correct, sort_order)
WHERE quiz.title = 'Daily English Check'
  AND q.prompt = 'Which sentence describes a routine?'
ON CONFLICT DO NOTHING;

INSERT INTO answer_options (question_id, label, text, is_correct, sort_order)
SELECT q.id, option_data.label, option_data.text, option_data.is_correct, option_data.sort_order
FROM questions q
JOIN quizzes quiz ON quiz.id = q.owner_id AND q.owner_type = 'QUIZ'
CROSS JOIN (
    VALUES
        ('A', 'Train times and hotel prices', TRUE, 1),
        ('B', 'Restaurant reviews only', FALSE, 2),
        ('C', 'Weather and shopping lists', FALSE, 3)
) AS option_data(label, text, is_correct, sort_order)
WHERE quiz.title = 'Reading and Grammar Review'
  AND q.prompt = 'What did Mina compare before booking?'
ON CONFLICT DO NOTHING;

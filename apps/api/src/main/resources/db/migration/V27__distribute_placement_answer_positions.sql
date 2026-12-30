-- Keep the answer text unchanged while distributing its visible position.
-- The skill and CEFR offsets prevent the first question of every section from
-- starting at the same option, while question order cycles through A/B/C/D.
WITH ranked_questions AS (
    SELECT
        id,
        answer_text,
        options_json,
        row_number() OVER (PARTITION BY skill, cefr_level ORDER BY id) - 1 AS question_offset,
        CASE skill
            WHEN 'VOCABULARY' THEN 0
            WHEN 'GRAMMAR' THEN 1
            WHEN 'READING' THEN 2
            WHEN 'LISTENING' THEN 3
            ELSE 0
        END AS skill_offset,
        CASE cefr_level
            WHEN 'A1' THEN 0
            WHEN 'A2' THEN 1
            WHEN 'B1' THEN 2
            WHEN 'B2' THEN 3
            WHEN 'C1' THEN 0
            WHEN 'C2' THEN 1
            ELSE 0
        END AS level_offset
    FROM placement_questions
    WHERE id ~ '^(VOC|GRA|REA|LIS)_'
      AND jsonb_typeof(options_json) = 'array'
      AND jsonb_array_length(options_json) = 4
), prepared_questions AS (
    SELECT
        ranked.id,
        ranked.answer_text,
        mod((ranked.question_offset + ranked.skill_offset + ranked.level_offset)::integer, 4) + 1 AS target_position,
        (
            SELECT jsonb_agg(option.value ORDER BY option.ordinality)
            FROM jsonb_array_elements_text(ranked.options_json) WITH ORDINALITY AS option(value, ordinality)
            WHERE option.value <> ranked.answer_text
        ) AS distractors
    FROM ranked_questions ranked
), reordered_questions AS (
    SELECT
        id,
        CASE target_position
            WHEN 1 THEN jsonb_build_array(answer_text, distractors ->> 0, distractors ->> 1, distractors ->> 2)
            WHEN 2 THEN jsonb_build_array(distractors ->> 0, answer_text, distractors ->> 1, distractors ->> 2)
            WHEN 3 THEN jsonb_build_array(distractors ->> 0, distractors ->> 1, answer_text, distractors ->> 2)
            ELSE jsonb_build_array(distractors ->> 0, distractors ->> 1, distractors ->> 2, answer_text)
        END AS options_json
    FROM prepared_questions
    WHERE jsonb_array_length(distractors) = 3
)
UPDATE placement_questions question
SET options_json = reordered.options_json
FROM reordered_questions reordered
WHERE question.id = reordered.id;


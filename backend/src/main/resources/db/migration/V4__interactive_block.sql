ALTER TABLE lesson_blocks ADD COLUMN interactive_spec TEXT;

ALTER TABLE lesson_blocks DROP CONSTRAINT lesson_blocks_type_shape;
ALTER TABLE lesson_blocks ADD CONSTRAINT lesson_blocks_type_shape CHECK (
    (type = 'CONTENT'              AND content_markdown IS NOT NULL AND exercise_id IS NULL     AND interactive_spec IS NULL) OR
    (type = 'EXERCISE'             AND exercise_id IS NOT NULL     AND content_markdown IS NULL AND interactive_spec IS NULL) OR
    (type = 'EXERCISE_PLACEHOLDER' AND content_markdown IS NULL    AND exercise_id IS NULL      AND interactive_spec IS NULL) OR
    (type = 'INTERACTIVE'          AND interactive_spec IS NOT NULL AND content_markdown IS NULL AND exercise_id IS NULL)
);

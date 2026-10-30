TRUNCATE lesson_position, exercise_options, lesson_blocks, exercises CASCADE;

ALTER TABLE lesson_blocks ADD COLUMN block_key TEXT NOT NULL;
ALTER TABLE lesson_blocks ADD CONSTRAINT uq_lesson_blocks_lesson_key UNIQUE (lesson_id, block_key);

CREATE TABLE lesson_position (
    user_id    UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    lesson_id  UUID        NOT NULL REFERENCES lessons(id) ON DELETE CASCADE,
    block_id   UUID        NOT NULL REFERENCES lesson_blocks(id) ON DELETE CASCADE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, lesson_id)
);

CREATE INDEX idx_lesson_position_block_id ON lesson_position(block_id);

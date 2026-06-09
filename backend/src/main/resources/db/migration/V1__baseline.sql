CREATE TABLE users (
    id            UUID PRIMARY KEY,
    email         TEXT NOT NULL UNIQUE,
    password_hash TEXT,
    name          TEXT NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE external_accounts (
    user_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    provider   VARCHAR(32) NOT NULL,
    subject_id VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (provider, subject_id)
);
CREATE INDEX idx_external_accounts_user_id ON external_accounts(user_id);

CREATE TABLE refresh_tokens (
    id         UUID PRIMARY KEY,
    user_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    issued_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ NOT NULL,
    rotated_at TIMESTAMPTZ
);
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);

CREATE TABLE subjects (
    id          UUID PRIMARY KEY,
    name        TEXT NOT NULL,
    description TEXT,
    order_index INT NOT NULL
);

CREATE TABLE topics (
    id           UUID PRIMARY KEY,
    subject_id   UUID NOT NULL REFERENCES subjects(id),
    parent_id    UUID REFERENCES topics(id),
    name         TEXT NOT NULL,
    order_index  INT NOT NULL,
    official_ref TEXT
);
CREATE INDEX idx_topics_subject_id ON topics(subject_id);

CREATE TABLE tracks (
    id          UUID PRIMARY KEY,
    subject_id  UUID NOT NULL REFERENCES subjects(id),
    title       TEXT NOT NULL,
    description TEXT,
    order_index INT NOT NULL
);
CREATE INDEX idx_tracks_subject_id ON tracks(subject_id);

CREATE TABLE lessons (
    id          UUID PRIMARY KEY,
    track_id    UUID NOT NULL REFERENCES tracks(id),
    title       TEXT NOT NULL,
    description TEXT,
    order_index INT NOT NULL,
    tags        TEXT NOT NULL DEFAULT '[]',
    summary     TEXT NOT NULL DEFAULT '[]'
);
CREATE INDEX idx_lessons_track_id ON lessons(track_id);

CREATE TABLE exercises (
    id             UUID PRIMARY KEY,
    type           TEXT NOT NULL,
    prompt         TEXT NOT NULL,
    difficulty     TEXT NOT NULL,
    topic_id       UUID REFERENCES topics(id),
    source_exam    TEXT,
    source_year    INT,
    source_ref     TEXT,
    explanation    TEXT,
    correct_answer TEXT
);
CREATE INDEX idx_exercises_topic_id ON exercises(topic_id);

CREATE TABLE lesson_blocks (
    id               UUID PRIMARY KEY,
    lesson_id        UUID NOT NULL REFERENCES lessons(id),
    order_index      INT NOT NULL,
    type             TEXT NOT NULL,
    content_markdown TEXT,
    exercise_id      UUID REFERENCES exercises(id),
    CONSTRAINT lesson_blocks_type_shape CHECK (
        (type = 'CONTENT'              AND content_markdown IS NOT NULL AND exercise_id IS NULL) OR
        (type = 'EXERCISE'             AND exercise_id IS NOT NULL     AND content_markdown IS NULL) OR
        (type = 'EXERCISE_PLACEHOLDER' AND content_markdown IS NULL    AND exercise_id IS NULL)
    )
);
CREATE INDEX idx_lesson_blocks_lesson_id ON lesson_blocks(lesson_id);

CREATE TABLE exercise_options (
    id          UUID PRIMARY KEY,
    exercise_id UUID NOT NULL REFERENCES exercises(id),
    order_index INT NOT NULL,
    text        TEXT NOT NULL,
    is_correct  BOOLEAN NOT NULL,
    feedback    TEXT
);
CREATE INDEX idx_exercise_options_exercise_id ON exercise_options(exercise_id);

CREATE TABLE lesson_progress (
    id           UUID PRIMARY KEY,
    user_id      UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    lesson_id    UUID NOT NULL REFERENCES lessons(id) ON DELETE CASCADE,
    completed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, lesson_id)
);
CREATE INDEX idx_lesson_progress_user_id ON lesson_progress(user_id);
CREATE INDEX idx_lesson_progress_lesson_id ON lesson_progress(lesson_id);

CREATE TABLE media_assets (
    id           UUID PRIMARY KEY,
    storage_key  TEXT NOT NULL UNIQUE,
    content_type TEXT NOT NULL,
    byte_size    BIGINT NOT NULL,
    checksum     TEXT NOT NULL,
    width        INT,
    height       INT,
    alt_text     TEXT NOT NULL,
    status       TEXT NOT NULL DEFAULT 'PENDING',
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT media_assets_status_check CHECK (status IN ('PENDING','CONFIRMED')),
    CONSTRAINT media_assets_content_type_check
        CHECK (content_type IN ('image/svg+xml','image/png','image/jpeg','image/webp'))
);

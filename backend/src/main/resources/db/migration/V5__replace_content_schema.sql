-- Drop orphaned V1 content tables (no entities, no production data). FK-dependency order.
DROP TABLE IF EXISTS lesson_progress;   -- owned by sub-project C; it will recreate
DROP TABLE IF EXISTS exercises;
DROP TABLE IF EXISTS lessons;
DROP TABLE IF EXISTS tracks;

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
    order_index INT NOT NULL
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
        (type = 'CONTENT'  AND content_markdown IS NOT NULL AND exercise_id IS NULL) OR
        (type = 'EXERCISE' AND exercise_id IS NOT NULL     AND content_markdown IS NULL)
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

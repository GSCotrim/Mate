DELETE FROM lesson_position;
DELETE FROM lesson_progress;
DELETE FROM exercise_options;
DELETE FROM lesson_blocks;
DELETE FROM exercises;
DELETE FROM lessons;
DELETE FROM tracks;
DELETE FROM subjects;
DELETE FROM users;

INSERT INTO users (id, name, email, password_hash, created_at)
VALUES ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Test User', 'test@example.com', NULL, now());

INSERT INTO subjects (id, name, description, order_index)
VALUES ('a1a1a1a1-a1a1-a1a1-a1a1-a1a1a1a1a1a1', 'Mathematics', 'Core maths', 1);

INSERT INTO tracks (id, subject_id, title, description, order_index)
VALUES ('b2b2b2b2-b2b2-b2b2-b2b2-b2b2b2b2b2b2', 'a1a1a1a1-a1a1-a1a1-a1a1-a1a1a1a1a1a1', 'Algebra', 'Equations and more', 1);

INSERT INTO lessons (id, track_id, title, description, order_index)
VALUES ('c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'b2b2b2b2-b2b2-b2b2-b2b2-b2b2b2b2b2b2', 'Introduction to Algebra', 'Learn the basics', 1);

INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id) VALUES
('d0d0d0d0-0000-0000-0000-000000000000', 'c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'b0', 0, 'CONTENT', 'Block 0', NULL),
('d0d0d0d0-0000-0000-0000-000000000001', 'c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'b1', 1, 'CONTENT', 'Block 1', NULL),
('d0d0d0d0-0000-0000-0000-000000000002', 'c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'b2', 2, 'CONTENT', 'Block 2', NULL),
('d0d0d0d0-0000-0000-0000-000000000003', 'c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'b3', 3, 'CONTENT', 'Block 3', NULL);

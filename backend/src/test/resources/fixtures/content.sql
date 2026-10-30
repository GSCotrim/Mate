DELETE FROM exercise_options;
DELETE FROM lesson_blocks;
DELETE FROM exercises;
DELETE FROM lessons;
DELETE FROM tracks;
DELETE FROM subjects;

INSERT INTO subjects (id, name, description, order_index)
VALUES ('a1a1a1a1-a1a1-a1a1-a1a1-a1a1a1a1a1a1', 'Mathematics', 'Core maths', 1);

INSERT INTO tracks (id, subject_id, title, description, order_index)
VALUES ('b2b2b2b2-b2b2-b2b2-b2b2-b2b2b2b2b2b2', 'a1a1a1a1-a1a1-a1a1-a1a1-a1a1a1a1a1a1', 'Algebra', 'Equations and more', 1);

INSERT INTO lessons (id, track_id, title, description, order_index)
VALUES ('c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'b2b2b2b2-b2b2-b2b2-b2b2-b2b2b2b2b2b2', 'Introduction to Algebra', 'Learn the basics', 1);

INSERT INTO exercises (id, type, prompt, difficulty, topic_id, source_exam, source_year, source_ref, explanation, correct_answer)
VALUES ('d4d4d4d4-d4d4-d4d4-d4d4-d4d4d4d4d4d4', 'MULTIPLE_CHOICE', 'What is 3 + 5?', 'EASY', NULL, NULL, NULL, NULL, 'Simple arithmetic addition', NULL);

INSERT INTO exercises (id, type, prompt, difficulty, topic_id, source_exam, source_year, source_ref, explanation, correct_answer)
VALUES ('e5e5e5e5-e5e5-e5e5-e5e5-e5e5e5e5e5e5', 'WRITTEN', 'Explain in your own words what a variable is.', 'MEDIUM', NULL, NULL, NULL, NULL, NULL, 'A variable is a symbol that represents an unknown or changing value.');

INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id)
VALUES ('f6f6f6f6-f6f6-f6f6-f6f6-f6f6f6f6f6f6', 'c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'b1', 1, 'CONTENT', '# Welcome to Algebra', NULL);

INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id)
VALUES ('17171717-1717-1717-1717-171717171717', 'c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'b2', 2, 'EXERCISE', NULL, 'd4d4d4d4-d4d4-d4d4-d4d4-d4d4d4d4d4d4');

INSERT INTO lesson_blocks (id, lesson_id, block_key, order_index, type, content_markdown, exercise_id)
VALUES ('28282828-2828-2828-2828-282828282828', 'c3c3c3c3-c3c3-c3c3-c3c3-c3c3c3c3c3c3', 'b3', 3, 'EXERCISE', NULL, 'e5e5e5e5-e5e5-e5e5-e5e5-e5e5e5e5e5e5');

INSERT INTO exercise_options (id, exercise_id, order_index, text, is_correct, feedback)
VALUES ('39393939-3939-3939-3939-393939393939', 'd4d4d4d4-d4d4-d4d4-d4d4-d4d4d4d4d4d4', 1, '8', TRUE, 'Correct! 3 + 5 equals 8.');

INSERT INTO exercise_options (id, exercise_id, order_index, text, is_correct, feedback)
VALUES ('40404040-4040-4040-4040-404040404040', 'd4d4d4d4-d4d4-d4d4-d4d4-d4d4d4d4d4d4', 2, '6', FALSE, NULL);

ALTER TABLE external_accounts DROP CONSTRAINT external_accounts_user_id_fkey;
ALTER TABLE external_accounts ADD CONSTRAINT external_accounts_user_id_fkey
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;

ALTER TABLE lesson_progress DROP CONSTRAINT lesson_progress_user_id_fkey;
ALTER TABLE lesson_progress ADD CONSTRAINT lesson_progress_user_id_fkey
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;
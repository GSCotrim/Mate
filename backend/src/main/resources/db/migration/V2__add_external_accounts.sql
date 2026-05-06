ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;

CREATE TABLE external_accounts (
    user_id    UUID NOT NULL REFERENCES users(id),
    provider   VARCHAR(32) NOT NULL,
    subject_id VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (provider, subject_id)
);

CREATE INDEX idx_external_accounts_user_id ON external_accounts(user_id);
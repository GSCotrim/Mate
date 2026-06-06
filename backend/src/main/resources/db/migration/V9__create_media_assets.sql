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

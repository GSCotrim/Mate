CREATE TABLE content_version (
    id          UUID PRIMARY KEY,
    version     TEXT NOT NULL,
    release_ref TEXT,
    bundle_hash TEXT NOT NULL,
    loaded_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_content_version_loaded_at ON content_version (loaded_at DESC);

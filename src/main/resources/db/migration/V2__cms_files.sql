CREATE TABLE about_page (
    id SMALLINT PRIMARY KEY,
    draft_content JSONB NOT NULL,
    published_content JSONB NOT NULL,
    draft_updated_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_about_page_singleton CHECK (id = 1)
);

CREATE TABLE resume_file (
    id SMALLINT PRIMARY KEY,
    storage_name VARCHAR(80) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sha256 VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_resume_file_singleton CHECK (id = 1),
    CONSTRAINT ck_resume_file_size CHECK (size_bytes >= 0)
);

CREATE TABLE android_releases (
    id UUID PRIMARY KEY,
    storage_name VARCHAR(80) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sha256 VARCHAR(64) NOT NULL,
    version_name VARCHAR(64) NOT NULL,
    version_code INTEGER NOT NULL,
    release_notes TEXT,
    minimum_android_version VARCHAR(32),
    published BOOLEAN NOT NULL,
    current_release BOOLEAN NOT NULL,
    uploaded_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_android_releases_size CHECK (size_bytes >= 0),
    CONSTRAINT ck_android_releases_version_code CHECK (version_code > 0)
);

CREATE UNIQUE INDEX uq_android_releases_current ON android_releases (current_release) WHERE current_release;
CREATE INDEX idx_android_releases_uploaded ON android_releases (uploaded_at);

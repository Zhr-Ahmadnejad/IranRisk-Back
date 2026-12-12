CREATE TABLE admin_roles (
    id UUID PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_admin_roles_name UNIQUE (name)
);

CREATE TABLE admin_users (
    id UUID PRIMARY KEY,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    enabled BOOLEAN NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_admin_users_username UNIQUE (username)
);

CREATE TABLE admin_user_roles (
    user_id UUID NOT NULL,
    role_id UUID NOT NULL,
    CONSTRAINT pk_admin_user_roles PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_admin_user_roles_user FOREIGN KEY (user_id) REFERENCES admin_users (id) ON DELETE CASCADE,
    CONSTRAINT fk_admin_user_roles_role FOREIGN KEY (role_id) REFERENCES admin_roles (id) ON DELETE CASCADE
);

CREATE TABLE admin_refresh_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    family_id UUID NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked BOOLEAN NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    replaced_by UUID NULL,
    CONSTRAINT uq_admin_refresh_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_admin_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES admin_users (id) ON DELETE CASCADE
);

CREATE INDEX idx_admin_refresh_tokens_family ON admin_refresh_tokens (family_id);
CREATE INDEX idx_admin_refresh_tokens_user ON admin_refresh_tokens (user_id);
CREATE INDEX idx_admin_refresh_tokens_expires ON admin_refresh_tokens (expires_at);

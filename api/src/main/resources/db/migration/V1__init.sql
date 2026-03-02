-- ==================== users ====================
CREATE TABLE users (
    id                    BIGSERIAL    PRIMARY KEY,
    provider              VARCHAR(20)  NOT NULL,
    provider_id           VARCHAR(255) NOT NULL,
    email                 VARCHAR(255) NOT NULL,
    nickname              VARCHAR(100) NOT NULL,
    profile_image_url     VARCHAR(512),
    role                  VARCHAR(10)  NOT NULL DEFAULT 'USER',
    instagram_connected   BOOLEAN      NOT NULL DEFAULT false,
    created_at            TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at            TIMESTAMP    NOT NULL DEFAULT now(),
    deleted_at            TIMESTAMP,
    CONSTRAINT uk_users_provider UNIQUE (provider, provider_id)
);

-- seed master user
INSERT INTO users (provider, provider_id, email, nickname, role)
VALUES ('MASTER', 'master-001', 'master@reelsup.local', 'Master', 'MASTER')
ON CONFLICT (provider, provider_id) DO NOTHING;

-- ==================== contents ====================
CREATE TABLE contents (
    id                  BIGSERIAL    PRIMARY KEY,
    user_id             BIGINT       NOT NULL REFERENCES users(id),
    caption             VARCHAR(2200),
    status              VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    fail_reason         VARCHAR(500),
    scheduled_at        TIMESTAMP,
    published_at        TIMESTAMP,
    instagram_media_id  VARCHAR(255),
    created_at          TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP    NOT NULL DEFAULT now(),
    deleted_at          TIMESTAMP
);

CREATE INDEX idx_contents_user_id ON contents(user_id);
CREATE INDEX idx_contents_status ON contents(status);
CREATE INDEX idx_contents_user_status ON contents(user_id, status) WHERE deleted_at IS NULL;
CREATE INDEX idx_contents_scheduled_at ON contents(scheduled_at) WHERE status = 'SCHEDULED' AND deleted_at IS NULL;

-- ==================== media ====================
CREATE TABLE media (
    id                  BIGSERIAL     PRIMARY KEY,
    content_id          BIGINT        NOT NULL REFERENCES contents(id),
    type                VARCHAR(30)   NOT NULL,
    url                 VARCHAR(1024) NOT NULL,
    original_file_name  VARCHAR(500)  NOT NULL,
    file_size           BIGINT        NOT NULL,
    sort_order          INT           NOT NULL DEFAULT 0,
    status              VARCHAR(20)   NOT NULL DEFAULT 'UPLOADED',
    storage_key         VARCHAR(1024) NOT NULL,
    created_at          TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP     NOT NULL DEFAULT now(),
    deleted_at          TIMESTAMP
);

CREATE INDEX idx_media_content_id ON media(content_id);
CREATE INDEX idx_media_status ON media(status) WHERE deleted_at IS NULL;

-- ==================== publish_logs ====================
CREATE TABLE publish_logs (
    id                 BIGSERIAL    PRIMARY KEY,
    content_id         BIGINT       NOT NULL REFERENCES contents(id),
    action             VARCHAR(30)  NOT NULL,
    result             VARCHAR(20)  NOT NULL,
    instagram_media_id VARCHAR(255),
    fail_reason        VARCHAR(500),
    created_at         TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at         TIMESTAMP    NOT NULL DEFAULT now(),
    deleted_at         TIMESTAMP
);

CREATE INDEX idx_publish_logs_content_id ON publish_logs(content_id);

-- ==================== ai_analysis_logs ====================
CREATE TABLE ai_analysis_logs (
    id         BIGSERIAL PRIMARY KEY,
    content_id BIGINT    NOT NULL REFERENCES contents(id),
    user_id    BIGINT    NOT NULL REFERENCES users(id),
    captions   TEXT      NOT NULL,
    hashtags   TEXT      NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    updated_at TIMESTAMP NOT NULL DEFAULT now(),
    deleted_at TIMESTAMP
);

CREATE INDEX idx_ai_analysis_logs_content_id ON ai_analysis_logs(content_id);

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

CREATE TABLE media (
    id                  BIGSERIAL    PRIMARY KEY,
    content_id          BIGINT       NOT NULL REFERENCES contents(id),
    type                VARCHAR(30)  NOT NULL,
    url                 VARCHAR(1024) NOT NULL,
    original_file_name  VARCHAR(500) NOT NULL,
    file_size           BIGINT       NOT NULL,
    sort_order          INT          NOT NULL DEFAULT 0,
    created_at          TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP    NOT NULL DEFAULT now(),
    deleted_at          TIMESTAMP
);

CREATE INDEX idx_media_content_id ON media(content_id);

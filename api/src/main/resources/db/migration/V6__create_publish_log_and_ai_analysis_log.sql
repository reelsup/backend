-- publish_logs
CREATE TABLE publish_logs (
    id                 BIGSERIAL    PRIMARY KEY,
    content_id         BIGINT       NOT NULL REFERENCES contents(id),
    action             VARCHAR(30)  NOT NULL,
    result             VARCHAR(20)  NOT NULL,
    instagram_media_id VARCHAR(255),
    fail_reason        VARCHAR(500),
    created_at         TIMESTAMP    NOT NULL DEFAULT now()
);
CREATE INDEX idx_publish_logs_content_id ON publish_logs(content_id);

-- ai_analysis_logs
CREATE TABLE ai_analysis_logs (
    id         BIGSERIAL PRIMARY KEY,
    content_id BIGINT    NOT NULL REFERENCES contents(id),
    user_id    BIGINT    NOT NULL REFERENCES users(id),
    captions   TEXT      NOT NULL,
    hashtags   TEXT      NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX idx_ai_analysis_logs_content_id ON ai_analysis_logs(content_id);

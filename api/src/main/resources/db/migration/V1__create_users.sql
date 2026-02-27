CREATE TABLE users (
    id                BIGSERIAL    PRIMARY KEY,
    provider          VARCHAR(20)  NOT NULL,
    provider_id       VARCHAR(255) NOT NULL,
    email             VARCHAR(255) NOT NULL,
    nickname          VARCHAR(100) NOT NULL,
    profile_image_url VARCHAR(512),
    role              VARCHAR(10)  NOT NULL DEFAULT 'USER',
    created_at        TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at        TIMESTAMP    NOT NULL DEFAULT now(),
    deleted_at        TIMESTAMP,
    CONSTRAINT uk_users_provider UNIQUE (provider, provider_id)
);

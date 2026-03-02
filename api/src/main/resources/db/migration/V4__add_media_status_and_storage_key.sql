ALTER TABLE media ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'UPLOADED';
ALTER TABLE media ADD COLUMN storage_key VARCHAR(1024) NOT NULL DEFAULT '';

-- 기존 데이터의 storage_key를 url에서 추출
UPDATE media
SET storage_key = SUBSTRING(url FROM 'https://storage\.reelsup\.local/(.+)')
WHERE storage_key = '' AND url LIKE 'https://storage.reelsup.local/%';

ALTER TABLE media ALTER COLUMN storage_key DROP DEFAULT;

CREATE INDEX idx_media_status ON media(status) WHERE deleted_at IS NULL;

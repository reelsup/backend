ALTER TABLE publish_logs ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE publish_logs ADD COLUMN deleted_at TIMESTAMP;

ALTER TABLE ai_analysis_logs ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE ai_analysis_logs ADD COLUMN deleted_at TIMESTAMP;

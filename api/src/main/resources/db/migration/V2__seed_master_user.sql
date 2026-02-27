INSERT INTO users (provider, provider_id, email, nickname, role)
VALUES ('MASTER', 'master-001', 'master@reelsup.local', 'Master', 'MASTER')
ON CONFLICT (provider, provider_id) DO NOTHING;

ALTER TABLE project_applications
    ADD COLUMN resume_id BIGINT,
    ADD COLUMN resume_snapshot TEXT,
    ADD COLUMN cover_letter VARCHAR(1000),
    ADD COLUMN updated_at TIMESTAMP;

UPDATE project_applications
SET updated_at = created_at
WHERE updated_at IS NULL;

CREATE INDEX idx_project_applications_user_created
    ON project_applications (user_id, created_at);

CREATE INDEX idx_project_applications_project_status
    ON project_applications (project_id, status);

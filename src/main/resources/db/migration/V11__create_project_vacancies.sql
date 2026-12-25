CREATE TABLE project_vacancies (
    id BIGSERIAL PRIMARY KEY,
    project_id BIGINT NOT NULL,
    created_by_id BIGINT NOT NULL,
    title VARCHAR(140) NOT NULL,
    description VARCHAR(2000),
    participation_format VARCHAR(20),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    closed_at TIMESTAMP,
    CONSTRAINT project_vacancies_status_check CHECK (status IN ('OPEN', 'CLOSED')),
    CONSTRAINT project_vacancies_participation_format_check
        CHECK (participation_format IS NULL OR participation_format IN ('ONLINE', 'OFFLINE', 'BOTH'))
);

CREATE TABLE vacancy_skills (
    vacancy_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    PRIMARY KEY (vacancy_id, skill_id)
);

CREATE INDEX idx_project_vacancies_project_status
    ON project_vacancies (project_id, status);

CREATE INDEX idx_project_vacancies_status_created
    ON project_vacancies (status, created_at);

ALTER TABLE project_applications
    ADD COLUMN vacancy_id BIGINT;

CREATE INDEX idx_project_applications_vacancy
    ON project_applications (vacancy_id);

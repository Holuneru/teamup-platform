CREATE TABLE resumes (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    desired_role VARCHAR(140),
    summary VARCHAR(2000),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    participation_format VARCHAR(20),
    availability VARCHAR(140),
    github_url VARCHAR(300),
    portfolio_url VARCHAR(300),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT resumes_status_check CHECK (status IN ('DRAFT', 'PUBLISHED')),
    CONSTRAINT resumes_participation_format_check
        CHECK (participation_format IS NULL OR participation_format IN ('ONLINE', 'OFFLINE', 'BOTH')),
    CONSTRAINT resumes_user_unique UNIQUE (user_id)
);

CREATE TABLE resume_skills (
    resume_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    PRIMARY KEY (resume_id, skill_id)
);

CREATE TABLE resume_experiences (
    id BIGSERIAL PRIMARY KEY,
    resume_id BIGINT NOT NULL,
    organization VARCHAR(140) NOT NULL,
    position VARCHAR(140) NOT NULL,
    start_period VARCHAR(7) NOT NULL,
    end_period VARCHAR(7),
    description VARCHAR(1000),
    sort_order INT NOT NULL DEFAULT 0
);

CREATE TABLE resume_projects (
    id BIGSERIAL PRIMARY KEY,
    resume_id BIGINT NOT NULL,
    title VARCHAR(140) NOT NULL,
    link VARCHAR(300),
    role VARCHAR(140),
    description VARCHAR(1000),
    sort_order INT NOT NULL DEFAULT 0
);

CREATE TABLE resume_education (
    id BIGSERIAL PRIMARY KEY,
    resume_id BIGINT NOT NULL,
    institution VARCHAR(140) NOT NULL,
    program VARCHAR(140),
    start_period VARCHAR(7),
    end_period VARCHAR(7),
    description VARCHAR(1000),
    sort_order INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_resume_experiences_resume ON resume_experiences (resume_id);
CREATE INDEX idx_resume_projects_resume ON resume_projects (resume_id);
CREATE INDEX idx_resume_education_resume ON resume_education (resume_id);

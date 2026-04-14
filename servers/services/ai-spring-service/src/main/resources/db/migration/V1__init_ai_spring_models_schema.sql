-- ai-spring-service dedicated schema
CREATE TYPE training_job_status AS ENUM ('QUEUED', 'TRAINING', 'COMPLETED', 'FAILED');

CREATE TABLE models (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    dataset_version_id BIGINT NOT NULL,
    model_type_id BIGINT NOT NULL,
    architecture VARCHAR(255) NOT NULL,
    status training_job_status NOT NULL DEFAULT 'QUEUED',
    hyperparameters JSONB,
    metrics JSONB,
    weights_path TEXT,
    logs TEXT,
    error_message TEXT,
    is_active BOOLEAN NOT NULL DEFAULT FALSE,
    started_at TIMESTAMP,
    finished_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);



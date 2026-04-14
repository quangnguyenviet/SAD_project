-- ai-spring-service dedicated schema
CREATE TYPE training_job_status AS ENUM ('QUEUED', 'TRAINING', 'COMPLETED', 'FAILED');

CREATE TABLE model_types (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE
);

INSERT INTO model_types (name) VALUES
('DETECT_CARD'),
('DETECT_FIELD'),
('RECOGNIZE_TEXT')
ON CONFLICT (name) DO NOTHING;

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
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_models_model_type
        FOREIGN KEY (model_type_id)
        REFERENCES model_types (id)
        ON DELETE RESTRICT
);

CREATE INDEX idx_models_status ON models (status);
CREATE INDEX idx_models_model_type_id ON models (model_type_id);
CREATE INDEX idx_models_dataset_version_id ON models (dataset_version_id);

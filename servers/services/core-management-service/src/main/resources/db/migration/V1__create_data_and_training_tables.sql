-- ==========================================
-- Core Management Service - Initial schema
-- Scope: Data Management + Training modules (merged model + training record)
-- Note: Temporarily skip user/project related parts
-- ==========================================

-- ---------- Enum types ----------
CREATE TYPE dataset_type AS ENUM ('OBJECT_DETECTION', 'OCR');
CREATE TYPE label_class_type AS ENUM ('ROI', 'CARD');
CREATE TYPE model_task_type AS ENUM ('DETECT_CARD', 'DETECT_FIELD', 'RECOGNIZE_TEXT');
CREATE TYPE training_job_status AS ENUM ('QUEUED', 'TRAINING', 'COMPLETED', 'FAILED');

-- ---------- Data Management ----------
CREATE TABLE datasets (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    type dataset_type NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE label_classes (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    type label_class_type NOT NULL
);

INSERT INTO label_classes (name, type) VALUES
('cccd_front', 'CARD'),
('id_number', 'ROI'),
('full_name', 'ROI'),
('dob', 'ROI'),
('gender', 'ROI'),
('nationality', 'ROI'),
('hometown', 'ROI'),
('address', 'ROI'),
('expiry', 'ROI');

CREATE TABLE images (
    id BIGSERIAL PRIMARY KEY,
    dataset_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    storage_path TEXT NOT NULL,
    width INT,
    height INT,
    CONSTRAINT fk_images_dataset
        FOREIGN KEY (dataset_id)
        REFERENCES datasets (id)
        ON DELETE CASCADE
);

CREATE TABLE annotations (
    id BIGSERIAL PRIMARY KEY,
    image_id BIGINT NOT NULL,
    label_class VARCHAR(255) NOT NULL,
    bbox_x DOUBLE PRECISION,
    bbox_y DOUBLE PRECISION,
    bbox_width DOUBLE PRECISION,
    bbox_height DOUBLE PRECISION,
    text_value TEXT,
    CONSTRAINT fk_annotations_image
        FOREIGN KEY (image_id)
        REFERENCES images (id)
        ON DELETE CASCADE
);

CREATE TABLE dataset_versions (
    id BIGSERIAL PRIMARY KEY,
    dataset_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    train_ratio DOUBLE PRECISION NOT NULL,
    validation_ratio DOUBLE PRECISION NOT NULL,
    test_ratio DOUBLE PRECISION NOT NULL,
    image_size INT,
    storage_url TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_dataset_versions_dataset
        FOREIGN KEY (dataset_id)
        REFERENCES datasets (id)
        ON DELETE CASCADE
);

-- ---------- Training ----------
CREATE TABLE models (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    dataset_version_id BIGINT NOT NULL,
    task_type model_task_type NOT NULL,
    architecture VARCHAR(255) NOT NULL,
    status training_job_status NOT NULL DEFAULT 'QUEUED',
    hyperparameters JSONB,
    metrics JSONB,
    weights_path TEXT,
    progress_percent INT,
    current_epoch INT,
    total_epoch INT,
    logs TEXT,
    error_message TEXT,
    is_active BOOLEAN NOT NULL DEFAULT FALSE,
    started_at TIMESTAMP,
    finished_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_models_dataset_version
        FOREIGN KEY (dataset_version_id)
        REFERENCES dataset_versions (id)
        ON DELETE RESTRICT
);

-- ---------- Indexes ----------
CREATE INDEX idx_images_dataset_id ON images (dataset_id);
CREATE INDEX idx_annotations_image_id ON annotations (image_id);
CREATE INDEX idx_label_classes_type ON label_classes (type);
CREATE INDEX idx_dataset_versions_dataset_id ON dataset_versions (dataset_id);
CREATE UNIQUE INDEX uk_dataset_versions_name ON dataset_versions (name);
CREATE INDEX idx_models_dataset_version_id ON models (dataset_version_id);
CREATE INDEX idx_models_status ON models (status);

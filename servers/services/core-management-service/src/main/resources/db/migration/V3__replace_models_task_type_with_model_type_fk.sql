-- Replace models.task_type enum with FK to model_types table

CREATE TABLE model_types (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE
);

INSERT INTO model_types (name) VALUES
('DETECT_CARD'),
('DETECT_FIELD'),
('RECOGNIZE_TEXT');

ALTER TABLE models ADD COLUMN model_type_id BIGINT;

UPDATE models
SET model_type_id = CASE task_type::text
    WHEN 'DETECT_CARD' THEN (SELECT id FROM model_types WHERE name = 'DETECT_CARD')
    WHEN 'RECOGNIZE_TEXT' THEN (SELECT id FROM model_types WHERE name = 'RECOGNIZE_TEXT')
    ELSE (SELECT id FROM model_types WHERE name = 'DETECT_FIELD')
END;

ALTER TABLE models
    ALTER COLUMN model_type_id SET NOT NULL,
    ADD CONSTRAINT fk_models_model_type
        FOREIGN KEY (model_type_id)
        REFERENCES model_types (id)
        ON DELETE RESTRICT;

CREATE INDEX idx_models_model_type_id ON models (model_type_id);

ALTER TABLE models DROP COLUMN task_type;
DROP TYPE IF EXISTS model_task_type;

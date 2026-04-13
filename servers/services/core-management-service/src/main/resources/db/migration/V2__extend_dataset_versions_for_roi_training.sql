ALTER TABLE dataset_versions
    ADD COLUMN IF NOT EXISTS name VARCHAR(255),
    ADD COLUMN IF NOT EXISTS validation_ratio DOUBLE PRECISION;

UPDATE dataset_versions
SET name = COALESCE(name, CONCAT('dataset_version_', id)),
    validation_ratio = COALESCE(validation_ratio, GREATEST(0, 1 - train_ratio - test_ratio));

ALTER TABLE dataset_versions
    ALTER COLUMN name SET NOT NULL,
    ALTER COLUMN validation_ratio SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uk_dataset_versions_name ON dataset_versions (name);

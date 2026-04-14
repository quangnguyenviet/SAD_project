-- Core no longer manages model/training metadata.
-- Ownership moved to ai-spring-service, model-type-service, architecture-service.

-- Drop dependent table first
DROP TABLE IF EXISTS models;

-- Drop reference tables now owned by dedicated services
DROP TABLE IF EXISTS model_types;
DROP TABLE IF EXISTS model_architectures;

-- Cleanup enum types that were only used by dropped model/training tables
DROP TYPE IF EXISTS training_job_status;
DROP TYPE IF EXISTS model_task_type;

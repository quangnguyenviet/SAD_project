CREATE TABLE model_architectures (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    task_type VARCHAR(100) NOT NULL
);

INSERT INTO model_architectures (name, task_type) VALUES
('YOLOv8', 'OBJECT_DETECTION'),
('YOLOv7', 'OBJECT_DETECTION'),
('YOLOv5', 'OBJECT_DETECTION'),
('RT-DETR', 'OBJECT_DETECTION'),
('VietOCR', 'OCR');

CREATE INDEX idx_model_architectures_task_type ON model_architectures (task_type);

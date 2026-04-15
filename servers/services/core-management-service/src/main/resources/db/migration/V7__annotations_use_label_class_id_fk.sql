-- Migrate annotations from text label column to FK label_class_id

ALTER TABLE annotations
    ADD COLUMN IF NOT EXISTS label_class_id BIGINT;

DO $$
BEGIN
    -- If old column is label_class (current schema)
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_name = 'annotations' AND column_name = 'label_class'
    ) THEN
        -- Ensure every label text has a row in label_classes
        INSERT INTO label_classes (name, type)
        SELECT DISTINCT a.label_class, 'ROI'::label_class_type
        FROM annotations a
        LEFT JOIN label_classes lc ON lower(lc.name) = lower(a.label_class)
        WHERE a.label_class IS NOT NULL
          AND btrim(a.label_class) <> ''
          AND lc.id IS NULL;

        UPDATE annotations a
        SET label_class_id = lc.id
        FROM label_classes lc
        WHERE a.label_class_id IS NULL
          AND a.label_class IS NOT NULL
          AND lower(lc.name) = lower(a.label_class);
    END IF;

    -- If old column is label_name (fallback for older variants)
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_name = 'annotations' AND column_name = 'label_name'
    ) THEN
        INSERT INTO label_classes (name, type)
        SELECT DISTINCT a.label_name, 'ROI'::label_class_type
        FROM annotations a
        LEFT JOIN label_classes lc ON lower(lc.name) = lower(a.label_name)
        WHERE a.label_name IS NOT NULL
          AND btrim(a.label_name) <> ''
          AND lc.id IS NULL;

        UPDATE annotations a
        SET label_class_id = lc.id
        FROM label_classes lc
        WHERE a.label_class_id IS NULL
          AND a.label_name IS NOT NULL
          AND lower(lc.name) = lower(a.label_name);
    END IF;
END $$;

ALTER TABLE annotations
    ALTER COLUMN label_class_id SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.table_constraints
        WHERE constraint_name = 'fk_annotations_label_class'
          AND table_name = 'annotations'
    ) THEN
        ALTER TABLE annotations
            ADD CONSTRAINT fk_annotations_label_class
                FOREIGN KEY (label_class_id)
                REFERENCES label_classes (id)
                ON DELETE RESTRICT;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_annotations_label_class_id ON annotations (label_class_id);

ALTER TABLE annotations
    DROP COLUMN IF EXISTS label_class,
    DROP COLUMN IF EXISTS label_name;

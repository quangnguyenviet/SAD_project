ALTER TABLE models
    DROP COLUMN IF EXISTS progress_percent,
    DROP COLUMN IF EXISTS current_epoch,
    DROP COLUMN IF EXISTS total_epoch;

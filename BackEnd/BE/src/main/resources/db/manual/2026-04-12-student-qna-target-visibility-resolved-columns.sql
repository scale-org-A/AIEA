-- Purpose:
-- Align existing student_qna schema with 2026-04-11 enrollment/qna expansion fields.
-- Safe to re-run (idempotent) on PostgreSQL.

ALTER TABLE student_qna
    ADD COLUMN IF NOT EXISTS target_type VARCHAR(20);

ALTER TABLE student_qna
    ADD COLUMN IF NOT EXISTS visibility VARCHAR(20);

ALTER TABLE student_qna
    ADD COLUMN IF NOT EXISTS resolved BOOLEAN;

UPDATE student_qna
SET target_type = 'INSTRUCTOR'
WHERE target_type IS NULL;

UPDATE student_qna
SET visibility = 'PUBLIC'
WHERE visibility IS NULL;

UPDATE student_qna
SET resolved = FALSE
WHERE resolved IS NULL;

ALTER TABLE student_qna
    ALTER COLUMN target_type SET DEFAULT 'INSTRUCTOR',
    ALTER COLUMN target_type SET NOT NULL,
    ALTER COLUMN visibility SET DEFAULT 'PUBLIC',
    ALTER COLUMN visibility SET NOT NULL,
    ALTER COLUMN resolved SET DEFAULT FALSE,
    ALTER COLUMN resolved SET NOT NULL;

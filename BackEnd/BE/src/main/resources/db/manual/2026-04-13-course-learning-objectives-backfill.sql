ALTER TABLE courses
    ADD COLUMN IF NOT EXISTS learning_objectives TEXT NOT NULL DEFAULT '';

UPDATE courses
SET learning_objectives = ''
WHERE learning_objectives IS NULL;


-- 1. Add the new relationship column as nullable initially
ALTER TABLE exam_levels
    ADD COLUMN exam_version_id BIGINT NULL;

-- 2. Associate the existing TRE 4.0 levels with version ID 1
UPDATE exam_levels
SET exam_version_id = 1
WHERE id IN (9, 10, 11, 12, 13)
  AND exam_id = 10;

-- 3. Validate that all existing levels have been mapped
-- This query should return zero rows
SELECT id, exam_id, name
FROM exam_levels
WHERE exam_version_id IS NULL;

-- 4. Make the new relationship mandatory
ALTER TABLE exam_levels
    MODIFY COLUMN exam_version_id BIGINT NOT NULL;

-- 5. Remove the old relationship constraints
ALTER TABLE exam_levels
    DROP FOREIGN KEY fk_exam_level_exam;

ALTER TABLE exam_levels
    DROP INDEX idx_exam_level_exam;

ALTER TABLE exam_levels
    DROP INDEX uk_exam_level_code;

-- 6. Add the new constraints
ALTER TABLE exam_levels
    ADD CONSTRAINT uk_exam_level_version_code
    UNIQUE (exam_version_id, code);

CREATE INDEX idx_exam_level_version
    ON exam_levels (exam_version_id);

ALTER TABLE exam_levels
    ADD CONSTRAINT fk_exam_level_version
    FOREIGN KEY (exam_version_id)
    REFERENCES exam_versions (id);

-- 7. Remove the old exam_id column
ALTER TABLE exam_levels
    DROP COLUMN exam_id;

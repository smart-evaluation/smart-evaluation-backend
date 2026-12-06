
-- =====================================================
-- V27: Create streams and associate existing subjects
-- =====================================================

-- 1. Create streams table
CREATE TABLE streams (
    id BIGINT NOT NULL AUTO_INCREMENT,

    exam_level_id BIGINT NOT NULL,

    name VARCHAR(100) NOT NULL,
    code VARCHAR(50) NOT NULL,
    description VARCHAR(500),

    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL DEFAULT 0,

    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,

    PRIMARY KEY (id),

    CONSTRAINT uk_stream_level_code
        UNIQUE (exam_level_id, code),

    CONSTRAINT fk_stream_exam_level
        FOREIGN KEY (exam_level_id)
        REFERENCES exam_levels (id)
);

CREATE INDEX idx_stream_exam_level
    ON streams (exam_level_id);


-- 2. Add stream_id to existing subjects table
ALTER TABLE subjects
    ADD COLUMN stream_id BIGINT NULL;


-- 3. Create GENERAL stream for every existing exam level
INSERT INTO streams (
    exam_level_id,
    name,
    code,
    description,
    is_active,
    display_order,
    created_at,
    updated_at
)
SELECT
    id,
    'General',
    'GENERAL',
    'Default general stream',
    TRUE,
    1,
    NOW(),
    NOW()
FROM exam_levels;


-- 4. Assign all existing subjects to GENERAL stream
UPDATE subjects s
JOIN streams st
    ON st.exam_level_id = s.exam_level_id
   AND st.code = 'GENERAL'
SET s.stream_id = st.id;


-- 5. Make stream_id mandatory
ALTER TABLE subjects
    MODIFY COLUMN stream_id BIGINT NOT NULL;


-- 6. Add foreign key from subjects to streams
ALTER TABLE subjects
    ADD CONSTRAINT fk_subject_stream
    FOREIGN KEY (stream_id)
    REFERENCES streams (id);


-- 7. Add index for subject stream lookup
CREATE INDEX idx_subject_stream
    ON subjects (stream_id);

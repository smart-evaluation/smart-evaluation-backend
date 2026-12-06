
CREATE TABLE class_session_exam_levels (
    id BIGINT NOT NULL AUTO_INCREMENT,

    class_session_id BIGINT NOT NULL,
    exam_level_id BIGINT NOT NULL,

    created_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    PRIMARY KEY (id),

    CONSTRAINT uk_class_session_exam_level
        UNIQUE (class_session_id, exam_level_id),

    CONSTRAINT fk_csel_class_session
        FOREIGN KEY (class_session_id)
        REFERENCES class_sessions(id),

    CONSTRAINT fk_csel_exam_level
        FOREIGN KEY (exam_level_id)
        REFERENCES exam_levels(id),

    INDEX idx_csel_exam_level (exam_level_id)
);

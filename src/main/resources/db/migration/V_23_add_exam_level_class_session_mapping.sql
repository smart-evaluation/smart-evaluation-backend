
CREATE TABLE exam_level_class_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    exam_level_id BIGINT NOT NULL,
    class_session_id BIGINT NOT NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT uk_exam_level_class_session
        UNIQUE (exam_level_id, class_session_id),

    CONSTRAINT fk_elcs_exam_level
        FOREIGN KEY (exam_level_id)
        REFERENCES exam_levels (id),

    CONSTRAINT fk_elcs_class_session
        FOREIGN KEY (class_session_id)
        REFERENCES class_sessions (id)
);

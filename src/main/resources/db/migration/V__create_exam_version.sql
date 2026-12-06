
CREATE TABLE exam_versions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,

    version_name VARCHAR(100) NOT NULL,
    version_code VARCHAR(50) NOT NULL,
    exam_year INT NOT NULL,

    description VARCHAR(1000) DEFAULT NULL,

    is_active TINYINT(1) NOT NULL DEFAULT 1,
    display_order INT NOT NULL DEFAULT 0,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    UNIQUE KEY uk_exam_version_code (exam_id, version_code),

    KEY idx_exam_version_year (exam_year),

    CONSTRAINT fk_exam_version_exam
        FOREIGN KEY (exam_id)
        REFERENCES exams(id)
) ENGINE=INNODB DEFAULT CHARSET=utf8mb4;
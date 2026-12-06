
CREATE TABLE class_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT,

    name VARCHAR(100) NOT NULL,
    start_class INT NOT NULL,
    end_class INT NOT NULL,
    display_order INT NOT NULL DEFAULT 0,

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT NULL
        ON UPDATE CURRENT_TIMESTAMP,

    created_by BIGINT NULL,
    updated_by BIGINT NULL,

    CONSTRAINT pk_class_sessions
        PRIMARY KEY (id),

    CONSTRAINT uk_class_sessions_name
        UNIQUE (name),

    CONSTRAINT chk_class_sessions_start
        CHECK (start_class BETWEEN 1 AND 12),

    CONSTRAINT chk_class_sessions_end
        CHECK (end_class BETWEEN 1 AND 12),

    CONSTRAINT chk_class_sessions_range
        CHECK (start_class <= end_class)
);

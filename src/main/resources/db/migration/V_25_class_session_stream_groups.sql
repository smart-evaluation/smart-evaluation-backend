
CREATE TABLE class_session_stream_groups (
    id BIGINT NOT NULL AUTO_INCREMENT,

    class_session_id BIGINT NOT NULL,
    stream_id BIGINT NOT NULL,
    academic_group_id BIGINT NOT NULL,

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT uk_class_session_stream
        UNIQUE (class_session_id, stream_id),

    CONSTRAINT fk_cssg_class_session
        FOREIGN KEY (class_session_id)
        REFERENCES class_sessions (id),

    CONSTRAINT fk_cssg_stream
        FOREIGN KEY (stream_id)
        REFERENCES streams (id),

    CONSTRAINT fk_cssg_academic_group
        FOREIGN KEY (academic_group_id)
        REFERENCES academic_groups (id)
);
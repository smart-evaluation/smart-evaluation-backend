
CREATE TABLE academic_group_subjects (
    academic_group_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_academic_group_subjects
        PRIMARY KEY (academic_group_id, subject_id),

    CONSTRAINT fk_ags_academic_group
        FOREIGN KEY (academic_group_id)
        REFERENCES academic_groups(id),

    CONSTRAINT fk_ags_subject
        FOREIGN KEY (subject_id)
        REFERENCES subjects(id)
);

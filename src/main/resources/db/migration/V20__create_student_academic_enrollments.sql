
CREATE TABLE student_academic_enrollments (
    id BIGINT NOT NULL AUTO_INCREMENT,

    student_id BIGINT NOT NULL,

    academic_group_id BIGINT NOT NULL,

    enrollment_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    enrolled_at DATETIME NOT NULL,

    created_at DATETIME NOT NULL,

    updated_at DATETIME NOT NULL,

    CONSTRAINT pk_student_academic_enrollments
        PRIMARY KEY (id),

    CONSTRAINT uk_student_academic_enrollment
        UNIQUE (student_id),

    CONSTRAINT fk_academic_enrollment_student
        FOREIGN KEY (student_id)
        REFERENCES users(id),

    CONSTRAINT fk_academic_enrollment_group
        FOREIGN KEY (academic_group_id)
        REFERENCES academic_groups(id)
);

CREATE INDEX idx_academic_enrollment_group
    ON student_academic_enrollments(academic_group_id);

CREATE INDEX idx_academic_enrollment_status
    ON student_academic_enrollments(enrollment_status);

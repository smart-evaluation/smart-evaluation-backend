
-- ============================================================
-- V8: SmartExam Question Bank and Sequential Slot Management
-- ============================================================

-- 1. QUESTION BANK
CREATE TABLE question_banks (
    id BIGINT NOT NULL AUTO_INCREMENT,

    exam_id BIGINT NOT NULL,
    exam_level_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    created_by BIGINT NOT NULL,

    name VARCHAR(200) NOT NULL,
    code VARCHAR(75) NOT NULL,

    total_questions INT NOT NULL DEFAULT 200,
    questions_per_slot INT NOT NULL DEFAULT 50,
    total_slots INT NOT NULL DEFAULT 4,

    distribution_type VARCHAR(20) NOT NULL DEFAULT 'RANDOM',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT uk_question_bank_code UNIQUE (code),

    CONSTRAINT fk_question_bank_exam
        FOREIGN KEY (exam_id) REFERENCES exams(id),

    CONSTRAINT fk_question_bank_level
        FOREIGN KEY (exam_level_id) REFERENCES exam_levels(id),

    CONSTRAINT fk_question_bank_subject
        FOREIGN KEY (subject_id) REFERENCES subjects(id),

    CONSTRAINT fk_question_bank_created_by
        FOREIGN KEY (created_by) REFERENCES users(id),

    INDEX idx_question_bank_exam (exam_id),
    INDEX idx_question_bank_subject (subject_id),
    INDEX idx_question_bank_status (status)
) ENGINE=InnoDB;


-- 2. QUESTION BANK SLOTS
CREATE TABLE question_bank_slots (
    id BIGINT NOT NULL AUTO_INCREMENT,

    question_bank_id BIGINT NOT NULL,
    exam_paper_id BIGINT NOT NULL,

    slot_number INT NOT NULL,
    slot_name VARCHAR(150) NOT NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT uk_bank_slot_number
        UNIQUE (question_bank_id, slot_number),

    CONSTRAINT uk_bank_slot_exam_paper
        UNIQUE (exam_paper_id),

    CONSTRAINT fk_bank_slot_bank
        FOREIGN KEY (question_bank_id)
        REFERENCES question_banks(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_bank_slot_exam_paper
        FOREIGN KEY (exam_paper_id)
        REFERENCES exam_papers(id),

    INDEX idx_bank_slot_bank (question_bank_id)
) ENGINE=InnoDB;


-- 3. STUDENT EXAM ENROLLMENTS
CREATE TABLE student_exam_enrollments (
    id BIGINT NOT NULL AUTO_INCREMENT,

    student_id BIGINT NOT NULL,
    question_bank_id BIGINT NOT NULL,

    enrollment_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    enrolled_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT uk_student_question_bank
        UNIQUE (student_id, question_bank_id),

    CONSTRAINT fk_enrollment_student
        FOREIGN KEY (student_id) REFERENCES users(id),

    CONSTRAINT fk_enrollment_question_bank
        FOREIGN KEY (question_bank_id)
        REFERENCES question_banks(id),

    INDEX idx_enrollment_student (student_id),
    INDEX idx_enrollment_bank (question_bank_id),
    INDEX idx_enrollment_status (enrollment_status)
) ENGINE=InnoDB;


-- 4. STUDENT SLOT ATTEMPTS
CREATE TABLE student_slot_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT,

    enrollment_id BIGINT NOT NULL,
    question_bank_slot_id BIGINT NOT NULL,
    exam_attempt_id BIGINT NOT NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT uk_enrollment_slot
        UNIQUE (enrollment_id, question_bank_slot_id),

    CONSTRAINT uk_student_slot_exam_attempt
        UNIQUE (exam_attempt_id),

    CONSTRAINT fk_slot_attempt_enrollment
        FOREIGN KEY (enrollment_id)
        REFERENCES student_exam_enrollments(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_slot_attempt_slot
        FOREIGN KEY (question_bank_slot_id)
        REFERENCES question_bank_slots(id),

    CONSTRAINT fk_slot_attempt_exam_attempt
        FOREIGN KEY (exam_attempt_id)
        REFERENCES exam_attempts(id),

    INDEX idx_slot_attempt_enrollment (enrollment_id),
    INDEX idx_slot_attempt_slot (question_bank_slot_id)
) ENGINE=InnoDB;

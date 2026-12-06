
CREATE TABLE academic_groups (
    id BIGINT NOT NULL AUTO_INCREMENT,

    code VARCHAR(75) NOT NULL,

    class_range VARCHAR(20) NOT NULL,

    stream_name VARCHAR(100) NOT NULL,

    display_order INT NOT NULL DEFAULT 0,

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at DATETIME NOT NULL,

    updated_at DATETIME NOT NULL,

    CONSTRAINT pk_academic_groups
        PRIMARY KEY (id),

    CONSTRAINT uk_academic_groups_code
        UNIQUE (code),

    CONSTRAINT uk_academic_groups_class_stream
        UNIQUE (class_range, stream_name)
);

CREATE INDEX idx_academic_groups_class_range
    ON academic_groups(class_range);

CREATE INDEX idx_academic_groups_active
    ON academic_groups(is_active);


-- Class 5-8

INSERT INTO academic_groups
(code, class_range, stream_name, display_order, is_active, created_at, updated_at)
VALUES
('CLASS_5_8_HINDI', '5-8', 'Hindi', 1, TRUE, NOW(), NOW()),
('CLASS_5_8_SCIENCE', '5-8', 'Science', 2, TRUE, NOW(), NOW()),
('CLASS_5_8_SOCIAL_SCIENCE', '5-8', 'Social Science', 3, TRUE, NOW(), NOW()),
('CLASS_5_8_MATHEMATICS', '5-8', 'Mathematics', 4, TRUE, NOW(), NOW()),
('CLASS_5_8_ENGLISH', '5-8', 'English', 5, TRUE, NOW(), NOW());


-- Class 9-10

INSERT INTO academic_groups
(code, class_range, stream_name, display_order, is_active, created_at, updated_at)
VALUES
('CLASS_9_10_HINDI', '9-10', 'Hindi', 1, TRUE, NOW(), NOW()),
('CLASS_9_10_SCIENCE', '9-10', 'Science', 2, TRUE, NOW(), NOW()),
('CLASS_9_10_SOCIAL_SCIENCE', '9-10', 'Social Science', 3, TRUE, NOW(), NOW()),
('CLASS_9_10_MATHEMATICS', '9-10', 'Mathematics', 4, TRUE, NOW(), NOW()),
('CLASS_9_10_ENGLISH', '9-10', 'English', 5, TRUE, NOW(), NOW());


-- Class 11-12

INSERT INTO academic_groups
(code, class_range, stream_name, display_order, is_active, created_at, updated_at)
VALUES
('CLASS_11_12_HINDI', '11-12', 'Hindi', 1, TRUE, NOW(), NOW()),
('CLASS_11_12_SSC', '11-12', 'SSC', 2, TRUE, NOW(), NOW()),
('CLASS_11_12_COMMERCE', '11-12', 'Commerce', 3, TRUE, NOW(), NOW()),
('CLASS_11_12_COMPUTER_SCIENCE', '11-12', 'Computer Science', 4, TRUE, NOW(), NOW()),
('CLASS_11_12_SCIENCE', '11-12', 'Science', 5, TRUE, NOW(), NOW()),
('CLASS_11_12_ART', '11-12', 'Art', 6, TRUE, NOW(), NOW()),
('CLASS_11_12_MUSIC', '11-12', 'Music', 7, TRUE, NOW(), NOW());

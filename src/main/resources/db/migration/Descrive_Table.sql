SHOW CREATE TABLE `smart-exam`.`exam_levels`;

/// Extra

ALTER TABLE `smart-exam`.`student_academic_enrollments`
MODIFY COLUMN `academic_group_id` BIGINT NULL;


ALTER TABLE `smart-exam`.`student_academic_enrollments`
    ADD COLUMN `class_session_id` BIGINT NULL,
    ADD COLUMN `stream_code` VARCHAR(50) NULL,
    ADD INDEX `idx_student_enrollment_class_stream`
        (`class_session_id`, `stream_code`),
    ADD CONSTRAINT `fk_student_enrollment_class_session`
        FOREIGN KEY (`class_session_id`)
        REFERENCES `smart-exam`.`class_sessions` (`id`);
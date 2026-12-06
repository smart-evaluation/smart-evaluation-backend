
package com.smartexam.user.repository;

import com.smartexam.user.entity.StudentAcademicEnrollment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentAcademicEnrollmentRepository
        extends JpaRepository<StudentAcademicEnrollment, Long> {

    List<StudentAcademicEnrollment>
    findAllByStudentIdAndEnrollmentStatus(
            Long studentId,
            String enrollmentStatus
    );

    Optional<StudentAcademicEnrollment>
    findByStudentIdAndEnrollmentStatus(
            Long studentId,
            String enrollmentStatus
    );

    boolean existsByStudentIdAndEnrollmentStatus(
            Long studentId,
            String enrollmentStatus
    );

    boolean existsByStudentIdAndAcademicGroupIdAndEnrollmentStatus(
            Long studentId,
            Long academicGroupId,
            String enrollmentStatus
    );

    Optional<StudentAcademicEnrollment>
    findByStudentIdAndAcademicGroupId(
            Long studentId,
            Long academicGroupId
    );

    Optional<StudentAcademicEnrollment>
    findByStudentId(
            Long studentId
    );
}

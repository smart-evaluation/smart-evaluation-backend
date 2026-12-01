
package com.smartexam.questionbank.repository;

import com.smartexam.questionbank.entity.StudentExamEnrollment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentExamEnrollmentRepository
        extends JpaRepository<StudentExamEnrollment, Long> {

    boolean existsByStudentIdAndQuestionBankId(
            Long studentId,
            Long questionBankId
    );

    Optional<StudentExamEnrollment> findByStudentIdAndQuestionBankId(
            Long studentId,
            Long questionBankId
    );

    List<StudentExamEnrollment> findByStudentIdAndEnrollmentStatus(
            Long studentId,
            String enrollmentStatus
    );

    List<StudentExamEnrollment> findByQuestionBankId(
            Long questionBankId
    );
}

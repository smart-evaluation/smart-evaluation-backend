package com.smartexam.questionbank.repository;

import com.smartexam.questionbank.entity.StudentSlotAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentSlotAttemptRepository
        extends JpaRepository<StudentSlotAttempt, Long> {

    List<StudentSlotAttempt> findByEnrollmentId(Long enrollmentId);

    Optional<StudentSlotAttempt> findByEnrollmentIdAndQuestionBankSlotId(
            Long enrollmentId,
            Long slotId
    );

    boolean existsByEnrollmentIdAndQuestionBankSlotId(
            Long enrollmentId,
            Long slotId
    );
}
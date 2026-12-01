
package com.smartexam.questionbank.service.impl;

import com.smartexam.questionbank.dto.request.EnrollStudentRequest;
import com.smartexam.questionbank.dto.response.StudentEnrollmentResponse;
import com.smartexam.questionbank.entity.QuestionBank;
import com.smartexam.questionbank.entity.StudentExamEnrollment;
import com.smartexam.questionbank.repository.QuestionBankRepository;
import com.smartexam.questionbank.repository.StudentExamEnrollmentRepository;
import com.smartexam.questionbank.service.StudentEnrollmentService;
import com.smartexam.user.entity.Role;
import com.smartexam.user.entity.User;
import com.smartexam.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class StudentEnrollmentServiceImpl
        implements StudentEnrollmentService {

    private final QuestionBankRepository questionBankRepository;
    private final StudentExamEnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    @Override
    public StudentEnrollmentResponse enrollStudent(
            Long questionBankId,
            EnrollStudentRequest request) {

        // 1. Validate request
        if (request == null
                || request.studentEmail() == null
                || request.studentEmail().isBlank()) {

            throw new IllegalArgumentException(
                    "Student email is required"
            );
        }

        // 2. Find question bank
        QuestionBank questionBank =
                questionBankRepository.findById(questionBankId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Question bank not found"
                                )
                        );

        // 3. Only published banks accept enrollment
        if (!"PUBLISHED".equalsIgnoreCase(
                questionBank.getStatus())) {

            throw new IllegalStateException(
                    "Students can enroll only in published question banks"
            );
        }

        // 4. Find student
        String email = request.studentEmail()
                .trim()
                .toLowerCase();

        User student = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Student not found with email: " + email
                        )
                );

        // 5. Validate account
        if (!Boolean.TRUE.equals(student.getEnabled())) {
            throw new IllegalStateException(
                    "Student account is disabled"
            );
        }

        if (!Boolean.TRUE.equals(student.getAccountNonLocked())) {
            throw new IllegalStateException(
                    "Student account is locked"
            );
        }

        // 6. Validate STUDENT role
        boolean isStudent = student.getRoles() != null
                && student.getRoles().stream()
                .map(Role::getName)
                .filter(roleName -> roleName != null)
                .anyMatch(roleName ->
                        "STUDENT".equalsIgnoreCase(roleName)
                                || "ROLE_STUDENT".equalsIgnoreCase(roleName)
                );

        if (!isStudent) {
            throw new IllegalArgumentException(
                    "Selected user does not have STUDENT role"
            );
        }

        // 7. Prevent duplicate enrollment
        boolean alreadyEnrolled =
                enrollmentRepository
                        .existsByStudentIdAndQuestionBankId(
                                student.getId(),
                                questionBank.getId()
                        );

        if (alreadyEnrolled) {
            throw new IllegalStateException(
                    "Student is already enrolled in this question bank"
            );
        }

        // 8. Create enrollment
        StudentExamEnrollment enrollment =
                StudentExamEnrollment.builder()
                        .student(student)
                        .questionBank(questionBank)
                        .enrollmentStatus("ACTIVE")
                        .build();

        StudentExamEnrollment savedEnrollment =
                enrollmentRepository.save(enrollment);

        // 9. Return response
        return new StudentEnrollmentResponse(
                savedEnrollment.getId(),
                student.getId(),
                student.getFullName(),
                student.getEmail(),
                questionBank.getId(),
                questionBank.getName(),
                savedEnrollment.getEnrollmentStatus(),
                savedEnrollment.getEnrolledAt()
        );
    }
}

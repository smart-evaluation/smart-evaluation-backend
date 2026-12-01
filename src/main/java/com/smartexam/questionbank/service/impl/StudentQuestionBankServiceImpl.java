package com.smartexam.questionbank.service.impl;

import com.smartexam.examattempt.dto.StartExamResponse;
import com.smartexam.examattempt.entity.ExamAttemptStatus;
import com.smartexam.examattempt.service.ExamAttemptService;

import com.smartexam.questionbank.dto.response.StudentQuestionBankResponse;
import com.smartexam.questionbank.dto.response.StudentSlotResponse;

import com.smartexam.questionbank.entity.QuestionBank;
import com.smartexam.questionbank.entity.QuestionBankSlot;
import com.smartexam.questionbank.entity.StudentExamEnrollment;
import com.smartexam.questionbank.entity.StudentSlotAttempt;

import com.smartexam.questionbank.repository.QuestionBankRepository;
import com.smartexam.questionbank.repository.QuestionBankSlotRepository;
import com.smartexam.questionbank.repository.StudentExamEnrollmentRepository;
import com.smartexam.questionbank.repository.StudentSlotAttemptRepository;

import com.smartexam.questionbank.service.StudentQuestionBankService;

import com.smartexam.user.entity.User;
import com.smartexam.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class StudentQuestionBankServiceImpl
        implements StudentQuestionBankService {

    private final UserRepository userRepository;

    private final QuestionBankRepository questionBankRepository;

    private final QuestionBankSlotRepository questionBankSlotRepository;

    private final StudentExamEnrollmentRepository enrollmentRepository;

    private final StudentSlotAttemptRepository slotAttemptRepository;

    private final ExamAttemptService examAttemptService;
    private final com.smartexam.examattempt.repository.ExamAttemptRepository
            examAttemptRepository;


    // =========================================================
    // GET MY QUESTION BANKS
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public List<StudentQuestionBankResponse> getMyQuestionBanks(
            String studentEmail) {

        User student = getStudent(studentEmail);

        List<StudentExamEnrollment> enrollments =
                enrollmentRepository.findByStudentIdAndEnrollmentStatus(
                        student.getId(),
                        "ACTIVE"
                );

        return enrollments.stream()
                .filter(enrollment ->
                        "PUBLISHED".equalsIgnoreCase(
                                enrollment.getQuestionBank().getStatus()
                        )
                )
                .map(enrollment ->
                        buildQuestionBankResponse(
                                enrollment.getQuestionBank(),
                                enrollment
                        )
                )
                .toList();
    }

    // =========================================================
    // GET QUESTION BANK SLOTS
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public StudentQuestionBankResponse getQuestionBankSlots(
            Long questionBankId,
            String studentEmail) {

        User student = getStudent(studentEmail);

        StudentExamEnrollment enrollment =
                getActiveEnrollment(
                        student.getId(),
                        questionBankId
                );

        QuestionBank bank = enrollment.getQuestionBank();

        validatePublishedBank(bank);

        return buildQuestionBankResponse(bank, enrollment);
    }

    // =========================================================
    // START SLOT
    // =========================================================

    @Override
    public StartExamResponse startSlot(
            Long questionBankId,
            Long slotId,
            String studentEmail) {

        User student = getStudent(studentEmail);

        StudentExamEnrollment enrollment =
                getActiveEnrollment(
                        student.getId(),
                        questionBankId
                );

        QuestionBank bank = enrollment.getQuestionBank();

        validatePublishedBank(bank);

        QuestionBankSlot slot = questionBankSlotRepository
                .findById(slotId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Question bank slot not found"
                        )
                );

        if (!slot.getQuestionBank().getId().equals(bank.getId())) {
            throw new IllegalArgumentException(
                    "This slot does not belong to the selected question bank"
            );
        }

        // Check whether this slot already has an attempt.
        var existingSlotAttempt =
                slotAttemptRepository
                        .findByEnrollmentIdAndQuestionBankSlotId(
                                enrollment.getId(),
                                slot.getId()
                        );

        if (existingSlotAttempt.isPresent()) {

            StudentSlotAttempt existing =
                    existingSlotAttempt.get();

            ExamAttemptStatus status =
                    existing.getExamAttempt().getStatus();

            if (status == ExamAttemptStatus.SUBMITTED
                    || status == ExamAttemptStatus.AUTO_SUBMITTED) {

                throw new IllegalArgumentException(
                        "This slot has already been submitted. "
                                + "Retakes are not allowed."
                );
            }

            if (status == ExamAttemptStatus.IN_PROGRESS) {

                // Existing attempt is resumed by the exam engine.
                return examAttemptService.startExam(
                        slot.getExamPaper().getId(),
                        studentEmail
                );
            }

            throw new IllegalArgumentException(
                    "This slot cannot be started"
            );
        }

        // A slot cannot start until its previous slot is submitted.
        validatePreviousSlotSubmitted(
                enrollment.getId(),
                slot
        );

        // Create the actual examination attempt.
        StartExamResponse response =
                examAttemptService.startExam(
                        slot.getExamPaper().getId(),
                        studentEmail
                );

        // Link the attempt to this student and slot.
        StudentSlotAttempt studentSlotAttempt =
                StudentSlotAttempt.builder()
                        .enrollment(enrollment)
                        .questionBankSlot(slot)
                        .examAttempt(
                                getExamAttemptReference(response.attemptId())
                        )
                        .build();

        slotAttemptRepository.save(studentSlotAttempt);

        return response;
    }

    // =========================================================
    // VALIDATE PREVIOUS SLOT
    // =========================================================

    private void validatePreviousSlotSubmitted(
            Long enrollmentId,
            QuestionBankSlot currentSlot) {

        Integer currentSlotNumber = currentSlot.getSlotNumber();

        if (currentSlotNumber == null || currentSlotNumber <= 1) {
            return;
        }

        QuestionBankSlot previousSlot =
                questionBankSlotRepository
                        .findByQuestionBankIdAndSlotNumber(
                                currentSlot.getQuestionBank().getId(),
                                currentSlotNumber - 1
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Previous slot not found"
                                )
                        );

        StudentSlotAttempt previousAttempt =
                slotAttemptRepository
                        .findByEnrollmentIdAndQuestionBankSlotId(
                                enrollmentId,
                                previousSlot.getId()
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Previous slot must be completed first"
                                )
                        );

        ExamAttemptStatus previousStatus =
                previousAttempt.getExamAttempt().getStatus();

        if (previousStatus != ExamAttemptStatus.SUBMITTED
                && previousStatus != ExamAttemptStatus.AUTO_SUBMITTED) {

            throw new IllegalArgumentException(
                    "Please submit the previous slot before starting this slot"
            );
        }
    }

    // =========================================================
    // BUILD QUESTION BANK RESPONSE
    // =========================================================

    private StudentQuestionBankResponse buildQuestionBankResponse(
            QuestionBank bank,
            StudentExamEnrollment enrollment) {

        List<QuestionBankSlot> slots =
                questionBankSlotRepository
                        .findByQuestionBankIdOrderBySlotNumberAsc(
                                bank.getId()
                        );

        List<StudentSlotResponse> slotResponses =
                slots.stream()
                        .sorted(Comparator.comparing(
                                QuestionBankSlot::getSlotNumber
                        ))
                        .map(slot ->
                                buildSlotResponse(
                                        enrollment.getId(),
                                        slot
                                )
                        )
                        .toList();

        return new StudentQuestionBankResponse(
                bank.getId(),
                bank.getName(),
                bank.getExam().getName(),
                bank.getExamLevel().getName(),
                bank.getSubject().getName(),
                bank.getTotalQuestions(),
                bank.getTotalSlots(),
                bank.getStatus(),
                slotResponses
        );
    }

    // =========================================================
    // BUILD SLOT RESPONSE
    // =========================================================

    private StudentSlotResponse buildSlotResponse(
            Long enrollmentId,
            QuestionBankSlot slot) {

        var paper = slot.getExamPaper();

        var existingAttempt =
                slotAttemptRepository
                        .findByEnrollmentIdAndQuestionBankSlotId(
                                enrollmentId,
                                slot.getId()
                        );

        String status = "LOCKED";
        Long attemptId = null;
        java.time.LocalDateTime submittedAt = null;

        if (existingAttempt.isPresent()) {

            var examAttempt =
                    existingAttempt.get().getExamAttempt();

            attemptId = examAttempt.getId();
            submittedAt = examAttempt.getSubmittedAt();

            if (examAttempt.getStatus()
                    == ExamAttemptStatus.IN_PROGRESS) {

                status = "IN_PROGRESS";

            } else if (
                    examAttempt.getStatus()
                            == ExamAttemptStatus.SUBMITTED
                            || examAttempt.getStatus()
                            == ExamAttemptStatus.AUTO_SUBMITTED) {

                status = "COMPLETED";
            }

        } else if (slot.getSlotNumber() != null
                && slot.getSlotNumber() == 1) {

            status = "AVAILABLE";

        } else if (isPreviousSlotCompleted(enrollmentId, slot)) {

            status = "AVAILABLE";
        }

        return new StudentSlotResponse(
                slot.getId(),
                slot.getSlotNumber(),
                slot.getSlotName(),
                paper.getId(),
                paper.getTitle(),
                paper.getQuestions().size(),
                paper.getDurationMinutes(),
                paper.getTotalMarks(),
                paper.getPassingMarks(),
                status,
                attemptId,
                submittedAt
        );
    }

    // =========================================================
    // CHECK PREVIOUS SLOT STATUS
    // =========================================================

    private boolean isPreviousSlotCompleted(
            Long enrollmentId,
            QuestionBankSlot currentSlot) {

        Integer slotNumber = currentSlot.getSlotNumber();

        if (slotNumber == null || slotNumber <= 1) {
            return true;
        }

        var previousSlot =
                questionBankSlotRepository
                        .findByQuestionBankIdAndSlotNumber(
                                currentSlot.getQuestionBank().getId(),
                                slotNumber - 1
                        );

        if (previousSlot.isEmpty()) {
            return false;
        }

        var previousAttempt =
                slotAttemptRepository
                        .findByEnrollmentIdAndQuestionBankSlotId(
                                enrollmentId,
                                previousSlot.get().getId()
                        );

        if (previousAttempt.isEmpty()) {
            return false;
        }

        ExamAttemptStatus status =
                previousAttempt.get().getExamAttempt().getStatus();

        return status == ExamAttemptStatus.SUBMITTED
                || status == ExamAttemptStatus.AUTO_SUBMITTED;
    }

    // =========================================================
    // COMMON VALIDATIONS
    // =========================================================

    private User getStudent(String studentEmail) {

        if (studentEmail == null || studentEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Student email is required"
            );
        }

        User student = userRepository.findByEmail(
                        studentEmail.trim().toLowerCase()
                )
                .orElseThrow(() ->
                        new IllegalArgumentException("Student not found")
                );

        if (!Boolean.TRUE.equals(student.getEnabled())) {
            throw new IllegalArgumentException(
                    "Student account is disabled"
            );
        }

        if (!Boolean.TRUE.equals(student.getAccountNonLocked())) {
            throw new IllegalArgumentException(
                    "Student account is locked"
            );
        }

        return student;
    }

    private StudentExamEnrollment getActiveEnrollment(
            Long studentId,
            Long questionBankId) {

        return enrollmentRepository
                .findByStudentIdAndQuestionBankId(
                        studentId,
                        questionBankId
                )
                .filter(enrollment ->
                        "ACTIVE".equalsIgnoreCase(
                                enrollment.getEnrollmentStatus()
                        )
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "You are not actively enrolled in this question bank"
                        )
                );
    }

    private void validatePublishedBank(QuestionBank bank) {

        if (!"PUBLISHED".equalsIgnoreCase(bank.getStatus())) {
            throw new IllegalArgumentException(
                    "This question bank is not published"
            );
        }
    }

    /*
     * Resolve the already-created ExamAttempt using its ID.
     * This helper requires ExamAttemptRepository.
     */
    private com.smartexam.examattempt.entity.ExamAttempt
    getExamAttemptReference(Long attemptId) {

        return examAttemptRepository.findById(attemptId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Created exam attempt could not be retrieved"
                        )
                );
    }
}
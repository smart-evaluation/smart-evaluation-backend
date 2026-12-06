package com.smartexam.exampaper.service.impl;

import com.smartexam.catalogue.entity.Exam;
import com.smartexam.catalogue.entity.ExamLevel;
import com.smartexam.catalogue.repository.ExamLevelRepository;
import com.smartexam.catalogue.repository.ExamRepository;

import com.smartexam.examattempt.repository.ExamAttemptRepository;
import com.smartexam.exampaper.dto.request.*;
import com.smartexam.exampaper.dto.response.*;
import com.smartexam.exampaper.entity.*;
import com.smartexam.exampaper.enums.ExamPaperStatus;
import com.smartexam.exampaper.exception.ExamPaperException;
import com.smartexam.exampaper.repository.*;
import com.smartexam.exampaper.service.ExamPaperService;

import com.smartexam.question.entity.Question;
import com.smartexam.question.repository.QuestionRepository;

import com.smartexam.user.entity.StudentAcademicEnrollment;
import com.smartexam.user.entity.User;
import com.smartexam.user.repository.StudentAcademicEnrollmentRepository;
import com.smartexam.user.repository.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.smartexam.catalogue.entity.AcademicGroup;
import com.smartexam.catalogue.repository.AcademicGroupRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.time.LocalDateTime;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@Transactional
public class ExamPaperServiceImpl implements ExamPaperService {

    private final ExamPaperRepository examPaperRepository;
    private final ExamRepository examRepository;
    private final ExamLevelRepository examLevelRepository;

    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final AcademicGroupRepository academicGroupRepository;
    private final StudentAcademicEnrollmentRepository studentAcademicEnrollmentRepository;
    private final ExamAttemptRepository examAttemptRepository;
    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public ExamPaperResponse createExamPaper(
            CreateExamPaperRequest request,
            String adminEmail
    ) {

        // Validate request
        if (request == null) {
            throw new ExamPaperException(
                    "Exam paper request is required"
            );
        }

        // Find exam
        Exam exam = examRepository.findById(request.examId())
                .orElseThrow(() ->
                        new ExamPaperException("Exam not found")
                );

        // Find exam level
        ExamLevel level = examLevelRepository.findById(
                request.examLevelId()
        ).orElseThrow(() ->
                new ExamPaperException("Exam level not found")
        );

        // Validate exam level belongs to selected exam
        if (!level.getExamVersion().getExam().getId()
                .equals(exam.getId())) {
            throw new ExamPaperException(
                    "Selected level does not belong to selected exam"
            );
        }

        // Validate academic group
        AcademicGroup academicGroup = academicGroupRepository
                .findByIdAndActiveTrue(request.academicGroupId())
                .orElseThrow(() ->
                        new ExamPaperException(
                                "Academic group not found or inactive"
                        )
                );

        if (academicGroup.getClassSession() == null
                || !Boolean.TRUE.equals(academicGroup.getClassSession().getActive())) {
            throw new ExamPaperException(
                    "Academic group class session is not configured or inactive"
            );
        }

        /*
         * Schedule validation:
         *
         * Both null      -> Flexible exam
         * Both provided  -> Scheduled exam
         * Only one       -> Invalid
         */

        // Validate passing marks
        if (request.passingMarks() == null
                || request.passingMarks().compareTo(BigDecimal.ZERO) < 0) {
            throw new ExamPaperException(
                    "Passing marks cannot be negative or null"
            );
        }

        // Find admin user
        User admin = userRepository.findByEmail(adminEmail)
                .orElseThrow(() ->
                        new ExamPaperException("Admin user not found")
                );

        // Create exam paper
        ExamPaper paper = ExamPaper.builder()
                .exam(exam)
                .examLevel(level)
                .academicGroup(academicGroup)
                .title(request.title().trim())
                .description(request.description())
                .instructions(request.instructions())
                .durationMinutes(request.durationMinutes())
                .totalMarks(BigDecimal.ZERO)
                .passingMarks(request.passingMarks())
                .negativeMarkingEnabled(
                        request.negativeMarkingEnabled()
                )
                .paperYear(request.paperYear())
                .paperMonth(request.paperMonth())
                .status(ExamPaperStatus.DRAFT)
                .createdBy(admin)
                .build();

        ExamPaper savedPaper = examPaperRepository.save(paper);

        return mapToResponse(savedPaper);
    }


    @Override
    @Transactional
    public ExamPaperResponse assignQuestions(
            Long examPaperId,
            AssignQuestionsRequest request
    ) {

        ExamPaper paper = examPaperRepository.findById(examPaperId)
                .orElseThrow(() ->
                        new ExamPaperException("Exam paper not found")
                );

        if (paper.getStatus() != ExamPaperStatus.DRAFT) {
            throw new ExamPaperException(
                    "Questions can only be assigned to draft papers"
            );
        }

        if (request == null
                || request.questions() == null
                || request.questions().isEmpty()) {
            throw new ExamPaperException(
                    "Please select at least one question"
            );
        }

        if (paper.getPassingMarks() == null) {
            throw new ExamPaperException(
                    "Passing marks are not configured for this exam paper"
            );
        }

        Set<Long> questionIds = new HashSet<>();
        Set<Integer> questionOrders = new HashSet<>();

        // Existing assigned question IDs and question orders
        Set<Long> existingQuestionIds = paper.getQuestions()
                .stream()
                .map(pq -> pq.getQuestion().getId())
                .collect(Collectors.toSet());

        Set<Integer> existingQuestionOrders = paper.getQuestions()
                .stream()
                .map(ExamPaperQuestion::getQuestionOrder)
                .collect(Collectors.toSet());

        // Start with marks already assigned to this paper
        BigDecimal proposedTotalMarks = paper.getQuestions()
                .stream()
                .map(ExamPaperQuestion::getMarks)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Question> questionsToAssign = new ArrayList<>();

        /*
         * First pass:
         * Validate the request and calculate the proposed total.
         * Do not modify the paper in this pass.
         */
        for (ExamPaperQuestionRequest item : request.questions()) {

            Long questionId = item.questionId();
            Integer questionOrder = item.questionOrder();

            if (!questionIds.add(questionId)) {
                throw new ExamPaperException(
                        "Duplicate question ID: " + questionId
                );
            }

            if (existingQuestionIds.contains(questionId)) {
                throw new ExamPaperException(
                        "Question is already assigned to this paper: "
                                + questionId
                );
            }

            if (!questionOrders.add(questionOrder)) {
                throw new ExamPaperException(
                        "Duplicate question order: " + questionOrder
                );
            }

            if (existingQuestionOrders.contains(questionOrder)) {
                throw new ExamPaperException(
                        "Question order already exists: " + questionOrder
                );
            }

            if (Boolean.FALSE.equals(paper.getNegativeMarkingEnabled())
                    && item.negativeMarks().compareTo(BigDecimal.ZERO) > 0) {

                throw new ExamPaperException(
                        "Negative marks must be zero when negative marking is disabled"
                );
            }

            Question question = questionRepository.findById(questionId)
                    .orElseThrow(() ->
                            new ExamPaperException(
                                    "Question not found: " + questionId
                            )
                    );

            if (!Boolean.TRUE.equals(question.getActive())) {
                throw new ExamPaperException(
                        "Inactive question cannot be assigned: " + questionId
                );
            }

            if (!question.getExamLevel().getId()
                    .equals(paper.getExamLevel().getId())) {

                throw new ExamPaperException(
                        "Question does not belong to the exam paper level"
                );
            }

            questionsToAssign.add(question);

            proposedTotalMarks = proposedTotalMarks.add(item.marks());
        }

        /*
         * Validate passing marks against the complete proposed total.
         */
        if (paper.getPassingMarks().compareTo(proposedTotalMarks) > 0) {
            throw new ExamPaperException(
                    "Passing marks (" + paper.getPassingMarks()
                            + ") cannot exceed total marks ("
                            + proposedTotalMarks + "). "
                            + "Please assign more questions or update passing marks."
            );
        }

        /*
         * Second pass:
         * Add the validated questions to the paper.
         */
        for (int i = 0; i < request.questions().size(); i++) {

            ExamPaperQuestionRequest item = request.questions().get(i);
            Question question = questionsToAssign.get(i);

            ExamPaperQuestion paperQuestion = ExamPaperQuestion.builder()
                    .question(question)
                    .questionOrder(item.questionOrder())
                    .marks(item.marks())
                    .negativeMarks(item.negativeMarks())
                    .build();

            paper.addQuestion(paperQuestion);
        }

        paper.setTotalMarks(proposedTotalMarks);

        ExamPaper savedPaper = examPaperRepository.save(paper);

        return mapToResponse(savedPaper);
    }

    @Override
    @Transactional(readOnly = true)
    public ExamPaperResponse getExamPaperById(Long examPaperId) {

        ExamPaper paper = examPaperRepository.findById(examPaperId)
                .orElseThrow(() ->
                        new ExamPaperException("Exam paper not found")
                );

        return mapToResponse(paper);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExamPaperResponse> getAllExamPapers() {

        return examPaperRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private ExamPaperResponse mapToResponse(ExamPaper paper) {

        List<ExamPaperQuestionResponse> questions =
                paper.getQuestions()
                        .stream()
                        .sorted((a, b) ->
                                a.getQuestionOrder()
                                        .compareTo(b.getQuestionOrder()))
                        .map(q -> new ExamPaperQuestionResponse(
                                q.getId(),
                                q.getQuestion().getId(),
                                q.getQuestion().getQuestionText(),
                                q.getQuestionOrder(),
                                q.getMarks(),
                                q.getNegativeMarks()
                        ))
                        .toList();

        // Academic group may be null for older exam papers
        AcademicGroup academicGroup = paper.getAcademicGroup();

        return new ExamPaperResponse(
                paper.getId(),
                paper.getExam().getId(),
                paper.getExam().getName(),

                paper.getExamLevel().getId(),
                paper.getExamLevel().getName(),

                // Academic group / class session fields
                academicGroup == null ? null : academicGroup.getId(),
                academicGroup == null || academicGroup.getClassSession() == null
                        ? null : academicGroup.getClassSession().getId(),
                academicGroup == null || academicGroup.getClassSession() == null
                        ? null : academicGroup.getClassSession().getName(),
                academicGroup == null ? null : academicGroup.getName(),

                paper.getTitle(),
                paper.getDescription(),
                paper.getInstructions(),

                paper.getDurationMinutes(),

                paper.getTotalMarks(),
                paper.getPassingMarks(),

                paper.getNegativeMarkingEnabled(),

                paper.getStartTime(),
                paper.getEndTime(),

                paper.getStatus(),

                questions,

                paper.getCreatedAt()
        );
    }

    @Override
    public void publishExamPaper(Long examPaperId) {

        ExamPaper paper = examPaperRepository.findById(examPaperId)
                .orElseThrow(() ->
                        new ExamPaperException("Exam paper not found")
                );

        if (paper.getStatus() != ExamPaperStatus.DRAFT) {
            throw new ExamPaperException(
                    "Only draft examination papers can be published"
            );
        }

        if (paper.getQuestions() == null || paper.getQuestions().isEmpty()) {
            throw new ExamPaperException(
                    "At least one question is required before publishing"
            );
        }

        BigDecimal calculatedTotal = paper.getQuestions()
                .stream()
                .map(ExamPaperQuestion::getMarks)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (calculatedTotal.compareTo(paper.getTotalMarks()) != 0) {
            throw new ExamPaperException(
                    "Exam paper total marks do not match assigned questions"
            );
        }

        if (paper.getPassingMarks().compareTo(calculatedTotal) > 0) {
            throw new ExamPaperException(
                    "Passing marks cannot exceed total marks"
            );
        }

        if (paper.getStartTime() != null && paper.getEndTime() != null
                && !paper.getEndTime().isAfter(paper.getStartTime())) {
            throw new ExamPaperException(
                    "Exam end time must be after start time"
            );
        }

        for (ExamPaperQuestion mapping : paper.getQuestions()) {

            Question question = mapping.getQuestion();

            if (!Boolean.TRUE.equals(question.getActive())) {
                throw new ExamPaperException(
                        "An assigned question is inactive: " + question.getId()
                );
            }

            if (!question.getExamLevel().getId()
                    .equals(paper.getExamLevel().getId())) {
                throw new ExamPaperException(
                        "An assigned question belongs to another exam level"
                );
            }
        }
        paper.setStatus(ExamPaperStatus.PUBLISHED);
        examPaperRepository.save(paper);
    }

    @Override
    public void closeExamPaper(Long examPaperId) {

        ExamPaper paper = examPaperRepository.findById(examPaperId)
                .orElseThrow(() ->
                        new ExamPaperException("Exam paper not found")
                );

        if (paper.getStatus() != ExamPaperStatus.PUBLISHED) {
            throw new ExamPaperException(
                    "Only published examination papers can be closed"
            );
        }

        paper.setStatus(ExamPaperStatus.CLOSED);

        examPaperRepository.save(paper);
    }



    @Override
    @Transactional(readOnly = true)
    public List<StudentExamPaperResponse> getPublishedExamPapers(
            String studentEmail
    ) {

        // Find the logged-in student.
        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ExamPaperException("Student not found")
                );

        // A student may have multiple active academic-group enrollments.
        List<StudentAcademicEnrollment> enrollments =
                studentAcademicEnrollmentRepository
                        .findAllByStudentIdAndEnrollmentStatus(
                                student.getId(),
                                "ACTIVE"
                        );

        if (enrollments == null || enrollments.isEmpty()) {
            throw new ExamPaperException(
                    "Active academic enrollment not found"
            );
        }

        Set<Long> academicGroupIds = enrollments.stream()
                .filter(enrollment -> enrollment.getAcademicGroup() != null)
                .map(enrollment -> enrollment.getAcademicGroup().getId())
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        if (academicGroupIds.isEmpty()) {
            throw new ExamPaperException(
                    "Active academic enrollment has no academic group"
            );
        }
        LocalDateTime now = LocalDateTime.now();
        // A student can see papers targeted to any of their active groups.
        return examPaperRepository
                .findByStatusOrderByCreatedAtDesc(
                        ExamPaperStatus.PUBLISHED
                )
                .stream()
                .filter(paper -> paper.getAcademicGroup() != null)
                .filter(paper ->
                        Boolean.TRUE.equals(
                                paper.getAcademicGroup().getActive()
                        )
                )
                .filter(paper ->
                        paper.getAcademicGroup().getClassSession() != null
                                && Boolean.TRUE.equals(
                                paper.getAcademicGroup()
                                        .getClassSession()
                                        .getActive()
                        )
                )
                .filter(paper ->
                        academicGroupIds.contains(
                                paper.getAcademicGroup().getId()
                        )
                )
                // Keep flexible papers and papers that have not ended.
                .filter(paper ->
                        paper.getEndTime() == null
                                || !paper.getEndTime().isBefore(now)
                )
                .map(paper -> {
                    AcademicGroup group = paper.getAcademicGroup();

                    return new StudentExamPaperResponse(
                            paper.getId(),
                            paper.getTitle(),
                            paper.getDescription(),

                            group.getId(),
                            group.getClassSession() == null
                                    ? null
                                    : group.getClassSession().getId(),
                            group.getClassSession() == null
                                    ? null
                                    : group.getClassSession().getName(),
                            group.getName(),

                            paper.getDurationMinutes(),
                            paper.getTotalMarks(),
                            paper.getPassingMarks(),
                            paper.getStartTime(),
                            paper.getEndTime(),
                            paper.getStatus().name(),

                            paper.getQuestions() == null
                                    ? 0
                                    : paper.getQuestions().size(),
                            paper.getPaperYear(),
                            paper.getPaperMonth()
                    );
                })
                .toList();
    }


    @Override
    @Transactional
    public ExamPaperResponse scheduleExamPaper(
            Long examPaperId,
            ExamPaperScheduleRequest request
    ) {

        ExamPaper paper = examPaperRepository.findById(examPaperId)
                .orElseThrow(() ->
                        new ExamPaperException("Exam paper not found")
                );

        if (paper.getStatus() == ExamPaperStatus.CLOSED) {
            throw new ExamPaperException(
                    "Closed examination papers cannot be scheduled"
            );
        }

        if (request == null) {
            throw new ExamPaperException(
                    "Schedule request is required"
            );
        }

        LocalDateTime startTime = request.startTime();
        LocalDateTime endTime = request.endTime();

        // Either both times are provided or both are empty.
        if ((startTime == null) != (endTime == null)) {
            throw new ExamPaperException(
                    "Enter both start and end times, or leave both empty for a flexible exam"
            );
        }

        // Validate scheduled exam
        if (startTime != null && !endTime.isAfter(startTime)) {
            throw new ExamPaperException(
                    "Exam end time must be after start time"
            );
        }

        // Both null means flexible exam
        paper.setStartTime(startTime);
        paper.setEndTime(endTime);

        ExamPaper updatedPaper = examPaperRepository.save(paper);

        return mapToResponse(updatedPaper);
    }

    @Override
    public ExamPaperResponse updateExamPaper(
            Long examPaperId,
            CreateExamPaperRequest request
    ) {
        ExamPaper paper = examPaperRepository.findById(examPaperId)
                .orElseThrow(() -> new ExamPaperException("Exam paper not found"));

        if (paper.getStatus() != ExamPaperStatus.DRAFT) {
            throw new ExamPaperException("Only draft exam papers can be edited");
        }

        if (examAttemptRepository.countByExamPaperId(examPaperId) > 0) {
            throw new ExamPaperException("Exam paper cannot be edited because student attempts already exist");
        }

        Exam exam = examRepository.findById(request.examId())
                .orElseThrow(() -> new ExamPaperException("Exam not found"));

        ExamLevel level = examLevelRepository.findById(request.examLevelId())
                .orElseThrow(() -> new ExamPaperException("Exam level not found"));

        if (!level.getExamVersion().getExam().getId()
                .equals(exam.getId())) {
            throw new ExamPaperException(
                    "Selected level does not belong to selected exam");
        }

        AcademicGroup group = academicGroupRepository
                .findByIdAndActiveTrue(request.academicGroupId())
                .orElseThrow(() -> new ExamPaperException("Academic group not found or inactive"));

        if (group.getClassSession() == null
                || !Boolean.TRUE.equals(group.getClassSession().getActive())) {
            throw new ExamPaperException("Academic group class session is not configured or inactive");
        }

        if (request.title() == null || request.title().isBlank()) {
            throw new ExamPaperException("Exam paper title is required");
        }
        if (request.durationMinutes() == null || request.durationMinutes() < 1
                || request.durationMinutes() > 600) {
            throw new ExamPaperException("Duration must be between 1 and 600 minutes");
        }
        if (request.passingMarks() == null
                || request.passingMarks().compareTo(BigDecimal.ZERO) < 0) {
            throw new ExamPaperException("Passing marks cannot be negative");
        }

        // If questions have already been attached, changing exam/level can invalidate them.
        if (!paper.getQuestions().isEmpty()
                && (!paper.getExam().getId().equals(exam.getId())
                || !paper.getExamLevel().getId().equals(level.getId()))) {
            throw new ExamPaperException("Remove or reassign questions before changing the exam or level");
        }

        paper.setExam(exam);
        paper.setExamLevel(level);
        paper.setAcademicGroup(group);
        paper.setTitle(request.title().trim());
        paper.setDescription(request.description());
        paper.setInstructions(request.instructions());
        paper.setDurationMinutes(request.durationMinutes());
        paper.setPassingMarks(request.passingMarks());
        paper.setNegativeMarkingEnabled(request.negativeMarkingEnabled());
        paper.setPaperYear(request.paperYear());
        paper.setPaperMonth(request.paperMonth());

        if (paper.getTotalMarks() != null
                && paper.getTotalMarks().compareTo(BigDecimal.ZERO) > 0
                && request.passingMarks().compareTo(paper.getTotalMarks()) > 0) {
            throw new ExamPaperException("Passing marks cannot exceed total marks");
        }

        return mapToResponse(examPaperRepository.save(paper));
    }

    @Override
    public void deleteExamPaper(Long examPaperId) {
        ExamPaper paper = examPaperRepository.findById(examPaperId)
                .orElseThrow(() -> new ExamPaperException("Exam paper not found"));

        if (paper.getStatus() != ExamPaperStatus.DRAFT) {
            throw new ExamPaperException("Only draft exam papers can be deleted");
        }

        if (examAttemptRepository.countByExamPaperId(examPaperId) > 0) {
            throw new ExamPaperException("Exam paper cannot be deleted because student attempts exist");
        }

        // ExamPaper.questions is configured with cascade ALL + orphanRemoval.
        examPaperRepository.delete(paper);
    }


    @Override
    @Transactional
    public void unpublishExamPaper(Long examPaperId) {

        ExamPaper paper = examPaperRepository
                .findById(examPaperId)
                .orElseThrow(() ->
                        new ExamPaperException(
                                "Exam paper not found"
                        )
                );

        // Only published papers can be unpublished
        if (paper.getStatus() != ExamPaperStatus.PUBLISHED) {
            throw new ExamPaperException(
                    "Only published exam papers can be unpublished"
            );
        }

        // Check whether any student attempt exists
        Long attemptCount = entityManager.createQuery(
                        "SELECT COUNT(a) FROM ExamAttempt a " +
                                "WHERE a.examPaper.id = :examPaperId",
                        Long.class
                )
                .setParameter("examPaperId", examPaperId)
                .getSingleResult();

        // Do not modify a paper after students have started
        if (attemptCount > 0) {
            throw new ExamPaperException(
                    "This exam paper cannot be unpublished " +
                            "because student attempts already exist"
            );
        }
        // Revert the paper to draft
        paper.setStatus(ExamPaperStatus.DRAFT);

        examPaperRepository.save(paper);
    }

}

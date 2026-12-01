package com.smartexam.examattempt.service.impl;

import com.smartexam.catalogue.exception.ResourceNotFoundException;
import com.smartexam.examattempt.dto.*;
import com.smartexam.examattempt.entity.*;
import com.smartexam.examattempt.exception.ExamAttemptException;
import com.smartexam.examattempt.repository.ExamAttemptAnswerRepository;
import com.smartexam.examattempt.repository.ExamAttemptRepository;
import com.smartexam.examattempt.service.ExamAttemptService;
import com.smartexam.exampaper.entity.ExamPaper;
import com.smartexam.exampaper.entity.ExamPaperQuestion;
import com.smartexam.exampaper.enums.ExamPaperStatus;
import com.smartexam.exampaper.repository.ExamPaperQuestionRepository;
import com.smartexam.exampaper.repository.ExamPaperRepository;
import com.smartexam.notification.dto.NotificationRequest;
import com.smartexam.notification.enums.NotificationType;
import com.smartexam.notification.service.NotificationService;
import com.smartexam.question.entity.Question;
import com.smartexam.question.entity.QuestionOption;
import com.smartexam.question.enums.QuestionType;
import com.smartexam.question.repository.QuestionOptionRepository;
import com.smartexam.question.repository.QuestionRepository;
import com.smartexam.user.entity.User;
import com.smartexam.user.repository.UserRepository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExamAttemptServiceImpl implements ExamAttemptService {

    private final ExamAttemptRepository attemptRepository;
    private final ExamPaperRepository examPaperRepository;
    private final UserRepository userRepository;
    private final QuestionRepository questionRepository;
    private final ExamAttemptAnswerRepository answerRepository;
    private final QuestionOptionRepository optionRepository;
    private final ExamPaperQuestionRepository examPaperQuestionRepository;
    private final EntityManager entityManager;
    private final NotificationService notificationService;

//    public ExamAttemptServiceImpl(
//            ExamAttemptRepository attemptRepository,
//            ExamPaperRepository examPaperRepository,
//            UserRepository userRepository, QuestionRepository questionRepository, ExamAttemptAnswerRepository answerRepository, QuestionOptionRepository optionRepository, ExamPaperQuestionRepository examPaperQuestionRepository, EntityManager entityManager) {
//
//        this.attemptRepository = attemptRepository;
//        this.examPaperRepository = examPaperRepository;
//        this.userRepository = userRepository;
//        this.questionRepository = questionRepository;
//        this.answerRepository = answerRepository;
//        this.optionRepository = optionRepository;
//        this.examPaperQuestionRepository = examPaperQuestionRepository;
//        this.entityManager = entityManager;
//    }

    @Override
    @Transactional
    public StartExamResponse startExam(
            Long examPaperId,
            String studentEmail) {

        // 1. Find logged-in student
        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ExamAttemptException("Student not found"));

        if (!Boolean.TRUE.equals(student.getEnabled())) {
            throw new ExamAttemptException(
                    "Your account is disabled");
        }

        // 2. Find exam paper
        ExamPaper paper = examPaperRepository.findById(examPaperId)
                .orElseThrow(() ->
                        new ExamAttemptException(
                                "Exam paper not found"));

        // 3. Verify publication status
        if (paper.getStatus() != ExamPaperStatus.PUBLISHED) {
            throw new ExamAttemptException(
                    "This examination is not published");
        }

        LocalDateTime now = LocalDateTime.now();

        // 4. Verify examination availability
        if (paper.getStartTime() != null
                && now.isBefore(paper.getStartTime())) {
            throw new ExamAttemptException(
                    "Examination has not started yet");
        }

        if (paper.getEndTime() != null
                && !now.isBefore(paper.getEndTime())) {
            throw new ExamAttemptException(
                    "Examination availability has ended");
        }

        // 5. Verify questions
        if (paper.getQuestions() == null
                || paper.getQuestions().isEmpty()) {
            throw new ExamAttemptException(
                    "No questions are assigned to this examination");
        }

        for (ExamPaperQuestion item : paper.getQuestions()) {
            if (!Boolean.TRUE.equals(item.getQuestion().getActive())) {
                throw new ExamAttemptException(
                        "This examination contains an inactive question");
            }
        }

        // 6. Prevent duplicate active attempts
        var existingAttempt =
                attemptRepository
                        .findByStudentIdAndExamPaperIdAndStatus(
                                student.getId(),
                                examPaperId,
                                ExamAttemptStatus.IN_PROGRESS
                        );

        if (existingAttempt.isPresent()) {
            ExamAttempt existing = existingAttempt.get();

            if (now.isBefore(existing.getExpiresAt())) {
                return toResponse(existing);
            }

            throw new ExamAttemptException(
                    "Your previous attempt has expired. "
                            + "It must be submitted before another attempt can start.");
        }

        // 7. Calculate server-controlled expiry
        LocalDateTime expiresAt =
                now.plusMinutes(paper.getDurationMinutes());

        if (paper.getEndTime() != null
                && expiresAt.isAfter(paper.getEndTime())) {
            expiresAt = paper.getEndTime();
        }

        // 8. Create attempt
        ExamAttempt attempt = new ExamAttempt();

        attempt.setExamPaper(paper);
        attempt.setStudent(student);
        attempt.setStartedAt(now);
        attempt.setExpiresAt(expiresAt);
        attempt.setStatus(ExamAttemptStatus.IN_PROGRESS);
        attempt.setTotalMarks(paper.getTotalMarks());

        ExamAttempt savedAttempt =
                attemptRepository.save(attempt);

        return toResponse(savedAttempt);
    }

    private StartExamResponse toResponse(ExamAttempt attempt) {

        ExamPaper paper = attempt.getExamPaper();

        return new StartExamResponse(
                attempt.getId(),
                paper.getId(),
                paper.getTitle(),
                paper.getDurationMinutes(),
                paper.getTotalMarks(),
                attempt.getStartedAt(),
                attempt.getExpiresAt(),
                attempt.getStatus()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public ExamAttemptQuestionsResponse getAttemptQuestions(
            Long attemptId,
            String studentEmail) {

        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ExamAttemptException("Student not found"));

        ExamAttempt attempt = attemptRepository
                .findByIdAndStudentId(attemptId, student.getId())
                .orElseThrow(() ->
                        new ExamAttemptException("Exam attempt not found"));

        if (attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS) {
            throw new ExamAttemptException(
                    "This exam attempt is no longer active");
        }

        if (!LocalDateTime.now().isBefore(attempt.getExpiresAt())) {
            throw new ExamAttemptException(
                    "Exam time has expired");
        }

        ExamPaper paper = attempt.getExamPaper();

        // Fetch previously saved answers
        List<ExamAttemptAnswer> savedAnswers =
                answerRepository.findByAttemptId(attemptId);

        Map<Long, ExamAttemptAnswer> answerMap =
                savedAnswers.stream().collect(
                        Collectors.toMap(
                                answer -> answer.getQuestion().getId(),
                                answer -> answer
                        )
                );

        List<StudentExamQuestionResponse> questions =
                paper.getQuestions().stream()
                        .sorted(Comparator.comparing(
                                ExamPaperQuestion::getQuestionOrder))
                        .map(item -> {

                            Question question = item.getQuestion();

                            List<StudentExamQuestionOptionResponse> options =
                                    question.getOptions().stream()
                                            .sorted(Comparator.comparing(
                                                    QuestionOption::getDisplayOrder))
                                            .map(option ->
                                                    new StudentExamQuestionOptionResponse(
                                                            option.getId(),
                                                            option.getOptionText(),
                                                            option.getDisplayOrder()
                                                    ))
                                            .toList();

                            ExamAttemptAnswer savedAnswer =
                                    answerMap.get(question.getId());

                            List<Long> selectedOptionIds =
                                    savedAnswer == null
                                            ? List.of()
                                            : savedAnswer.getSelectedOptions()
                                            .stream()
                                            .map(selected ->
                                                    selected.getOption().getId())
                                            .toList();

                            String answerText =
                                    savedAnswer == null
                                            ? null
                                            : savedAnswer.getAnswerText();

                            boolean answered =
                                    !selectedOptionIds.isEmpty()
                                            || (answerText != null
                                            && !answerText.isBlank());

                            return new StudentExamQuestionResponse(
                                    question.getId(),
                                    question.getQuestionText(),
                                    question.getQuestionType().name(),
                                    question.getDifficulty().name(),
                                    item.getMarks(),
                                    options,
                                    selectedOptionIds,
                                    answerText,
                                    answered
                            );
                        })
                        .toList();

        return new ExamAttemptQuestionsResponse(
                attempt.getId(),
                paper.getTitle(),
                attempt.getStartedAt(),
                attempt.getExpiresAt(),
                questions
        );
    }
    /*@Override
    @Transactional
    public SaveAnswerResponse saveAnswer(
            Long attemptId,
            String studentEmail,
            SaveAnswerRequest request) {

        // 1. Validate request
        if (request == null || request.questionId() == null) {
            throw new ExamAttemptException("Question ID is required");
        }

        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ExamAttemptException("Student not found"));

        // 2. Lock the parent attempt to serialize answer writes
        ExamAttempt attempt = attemptRepository
                .findByIdAndStudentIdForUpdate(attemptId, student.getId())
                .orElseThrow(() ->
                        new ExamAttemptException("Exam attempt not found"));

        // 3. Validate attempt
        if (attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS) {
            throw new ExamAttemptException(
                    "This exam attempt is no longer active");
        }

        if (attempt.getExpiresAt() == null
                || !attempt.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new ExamAttemptException("Examination time has expired");
        }

        // 4. Verify question belongs to this exam
        ExamPaperQuestion paperQuestion =
                attempt.getExamPaper().getQuestions().stream()
                        .filter(item -> item.getQuestion().getId()
                                .equals(request.questionId()))
                        .findFirst()
                        .orElseThrow(() ->
                                new ExamAttemptException(
                                        "Question does not belong to this exam"));

        Question question = paperQuestion.getQuestion();
        QuestionType questionType = question.getQuestionType();

        // 5. Normalize selected options
        List<Long> selectedIds = request.selectedOptionIds() == null
                ? List.of()
                : new ArrayList<>(request.selectedOptionIds());

        if (selectedIds.stream().anyMatch(Objects::isNull)) {
            throw new ExamAttemptException(
                    "Selected option IDs cannot contain null");
        }

        if (selectedIds.size()
                != selectedIds.stream().distinct().count()) {
            throw new ExamAttemptException(
                    "Duplicate selected options are not allowed");
        }

        String answerText = request.answerText();

        if (answerText != null && answerText.length() > 10000) {
            throw new ExamAttemptException(
                    "Answer text exceeds the maximum length");
        }

        if (answerText != null && !answerText.isBlank()
                && !selectedIds.isEmpty()) {
            throw new ExamAttemptException(
                    "Submit either selected options or answer text, not both");
        }

        // 6. Validate answer type
        if (questionType == QuestionType.NUMERICAL
                || questionType == QuestionType.DESCRIPTIVE) {

            if (!selectedIds.isEmpty()) {
                throw new ExamAttemptException(
                        "This question requires a text answer");
            }

        } else {
            if (answerText != null && !answerText.isBlank()) {
                throw new ExamAttemptException(
                        "This question requires option selection");
            }
        }

        // 7. Load and validate selected options
        List<QuestionOption> options =
                selectedIds.isEmpty()
                        ? List.of()
                        : optionRepository.findAllById(selectedIds);

        if (options.size() != selectedIds.size()) {
            throw new ExamAttemptException(
                    "One or more selected options are invalid");
        }

        boolean invalidOption = options.stream()
                .anyMatch(option ->
                        option.getQuestion() == null
                                || !option.getQuestion().getId()
                                .equals(question.getId()));

        if (invalidOption) {
            throw new ExamAttemptException(
                    "Selected option does not belong to this question");
        }

        // 8. Validate single-choice questions
        if ((questionType == QuestionType.SINGLE_CHOICE
                || questionType == QuestionType.TRUE_FALSE)
                && selectedIds.size() > 1) {

            throw new ExamAttemptException(
                    "Only one option can be selected");
        }

        // 9. Find existing answer or create a new one
        ExamAttemptAnswer answer = answerRepository
                .findByAttemptIdAndQuestionId(
                        attemptId,
                        question.getId())
                .orElseGet(() -> {
                    ExamAttemptAnswer newAnswer =
                            new ExamAttemptAnswer();

                    newAnswer.setAttempt(attempt);
                    newAnswer.setQuestion(question);

                    return newAnswer;
                });

        // 10. Update answer text
        answer.setAnswerText(
                answerText == null || answerText.isBlank()
                        ? null
                        : answerText.trim());

        // 11. Replace selected options safely
        answer.clearSelectedOptions();
        // Flush the deletions before inserting replacement options
        entityManager.flush();

        for (QuestionOption option : options) {
            answer.addSelectedOption(
                    new ExamAttemptAnswerOption(answer, option));
        }

        // 12. Save and flush within the transaction
        ExamAttemptAnswer savedAnswer =
                answerRepository.saveAndFlush(answer);

        return new SaveAnswerResponse(
                attemptId,
                question.getId(),
                "Answer saved successfully",
                savedAnswer.getSavedAt());
    }*/

    @Override
    @Transactional
    public SaveAnswerResponse saveAnswer(
            Long attemptId,
            String studentEmail,
            SaveAnswerRequest request) {

        // 1. Validate request
        if (request == null || request.questionId() == null) {
            throw new ExamAttemptException("Question ID is required");
        }

        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ExamAttemptException("Student not found"));

        // 2. Lock parent attempt to serialize answer writes
        ExamAttempt attempt = attemptRepository
                .findByIdAndStudentIdForUpdate(attemptId, student.getId())
                .orElseThrow(() ->
                        new ExamAttemptException("Exam attempt not found"));

        // 3. Validate attempt status
        if (attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS) {
            throw new ExamAttemptException(
                    "This exam attempt is no longer active");
        }

        if (attempt.getExpiresAt() == null
                || !attempt.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new ExamAttemptException(
                    "Examination time has expired");
        }

        // 4. Verify question belongs to this exam
        ExamPaperQuestion paperQuestion =
                attempt.getExamPaper().getQuestions().stream()
                        .filter(item -> item.getQuestion().getId()
                                .equals(request.questionId()))
                        .findFirst()
                        .orElseThrow(() ->
                                new ExamAttemptException(
                                        "Question does not belong to this exam"));

        Question question = paperQuestion.getQuestion();
        QuestionType questionType = question.getQuestionType();

        // 5. Normalize selected options
        List<Long> selectedIds = request.selectedOptionIds() == null
                ? List.of()
                : new ArrayList<>(request.selectedOptionIds());

        if (selectedIds.stream().anyMatch(Objects::isNull)) {
            throw new ExamAttemptException(
                    "Selected option IDs cannot contain null");
        }

        if (selectedIds.size()
                != selectedIds.stream().distinct().count()) {
            throw new ExamAttemptException(
                    "Duplicate selected options are not allowed");
        }

        String answerText = request.answerText();

        if (answerText != null && answerText.length() > 10000) {
            throw new ExamAttemptException(
                    "Answer text exceeds the maximum length");
        }

        if (answerText != null && !answerText.isBlank()
                && !selectedIds.isEmpty()) {
            throw new ExamAttemptException(
                    "Submit either selected options or answer text, not both");
        }

        // 6. Validate answer type
        if (questionType == QuestionType.NUMERICAL
                || questionType == QuestionType.DESCRIPTIVE) {

            if (!selectedIds.isEmpty()) {
                throw new ExamAttemptException(
                        "This question requires a text answer");
            }

        } else {
            if (answerText != null && !answerText.isBlank()) {
                throw new ExamAttemptException(
                        "This question requires option selection");
            }
        }

        // 7. Load and validate selected options
        List<QuestionOption> options = selectedIds.isEmpty()
                ? List.of()
                : optionRepository.findAllById(selectedIds);

        if (options.size() != selectedIds.size()) {
            throw new ExamAttemptException(
                    "One or more selected options are invalid");
        }

        boolean invalidOption = options.stream()
                .anyMatch(option ->
                        option.getQuestion() == null
                                || !option.getQuestion().getId()
                                .equals(question.getId()));

        if (invalidOption) {
            throw new ExamAttemptException(
                    "Selected option does not belong to this question");
        }

        // 8. Validate single-choice questions
        if ((questionType == QuestionType.SINGLE_CHOICE
                || questionType == QuestionType.TRUE_FALSE)
                && selectedIds.size() > 1) {

            throw new ExamAttemptException(
                    "Only one option can be selected");
        }

        // 9. Find existing answer or create a new one
        Optional<ExamAttemptAnswer> existingAnswer =
                answerRepository.findByAttemptIdAndQuestionId(
                        attemptId,
                        question.getId()
                );

        boolean isNewAnswer = existingAnswer.isEmpty();

        ExamAttemptAnswer answer = existingAnswer.orElseGet(() -> {
            ExamAttemptAnswer newAnswer = new ExamAttemptAnswer();
            newAnswer.setAttempt(attempt);
            newAnswer.setQuestion(question);
            return newAnswer;
        });

        // 10. Update answer text
        answer.setAnswerText(
                answerText == null || answerText.isBlank()
                        ? null
                        : answerText.trim()
        );

        // Clear legacy single-option field
        answer.setSelectedOption(null);

        // 11. Remove previously selected options
        answer.clearSelectedOptions();

        // Persist new parent answer before inserting child options
        if (isNewAnswer) {
            entityManager.persist(answer);
        }

        // Execute orphan deletions before adding replacements
        entityManager.flush();

        // 12. Add newly selected options
        for (QuestionOption option : options) {
            answer.addSelectedOption(
                    new ExamAttemptAnswerOption(answer, option)
            );
        }

        // Flush the updated answer and selected options
        entityManager.flush();

        // 13. Return response
        return new SaveAnswerResponse(
                attemptId,
                question.getId(),
                "Answer saved successfully",
                answer.getSavedAt()
        );
    }



    private static QuestionType getQuestionType(Question question, List<Long> selectedIds, String answerText) {
        QuestionType questionType = question.getQuestionType();

        // 8. Validate according to question type
        if (questionType == QuestionType.NUMERICAL
                || questionType == QuestionType.DESCRIPTIVE) {

            if (!selectedIds.isEmpty()) {
                throw new ExamAttemptException(
                        "This question requires a text answer");
            }

        } else {

            if (answerText != null && !answerText.isBlank()) {
                throw new ExamAttemptException(
                        "This question requires option selection");
            }
        }
        return questionType;
    }

    @Override
    @Transactional
    public SubmitExamResponse submitExam(
            Long attemptId,
            String studentEmail) {

        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ExamAttemptException("Student not found"));

        ExamAttempt attempt = attemptRepository
                .findByIdAndStudentIdForUpdate(
                        attemptId,
                        student.getId()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Exam attempt not found"));

        // Idempotency: return the existing result if already submitted.
        if (attempt.getStatus() == ExamAttemptStatus.SUBMITTED
                || attempt.getStatus() == ExamAttemptStatus.AUTO_SUBMITTED) {
            return toSubmitResponse(attempt);
        }

        if (attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS) {
            throw new ExamAttemptException(
                    "This examination cannot be submitted");
        }

        LocalDateTime now = LocalDateTime.now();

        boolean autoSubmitted = !now.isBefore(attempt.getExpiresAt());

        var paper = attempt.getExamPaper();

        List<ExamAttemptAnswer> answers =
                answerRepository.findByAttemptId(attemptId);

        Map<Long, ExamAttemptAnswer> answerMap =
                answers.stream().collect(Collectors.toMap(
                        answer -> answer.getQuestion().getId(),
                        answer -> answer
                ));

        BigDecimal obtainedMarks = BigDecimal.ZERO;
        boolean manualReviewRequired = false;

        for (ExamPaperQuestion paperQuestion : paper.getQuestions()) {

            Question question = paperQuestion.getQuestion();

            ExamAttemptAnswer answer = answerMap.get(question.getId());

            // Unanswered questions receive zero.
            if (answer == null) {
                continue;
            }

            QuestionType questionType = question.getQuestionType();

            if (questionType == QuestionType.NUMERICAL
                    || questionType == QuestionType.DESCRIPTIVE) {

                boolean hasTextAnswer =
                        answer.getAnswerText() != null
                                && !answer.getAnswerText().isBlank();

                if (hasTextAnswer) {
                    manualReviewRequired = true;
                }

                continue;
            }

            Set<Long> selectedOptionIds =
                    answer.getSelectedOptions().stream()
                            .map(selected ->
                                    selected.getOption().getId())
                            .collect(Collectors.toSet());

            Set<Long> correctOptionIds =
                    question.getOptions().stream()
                            .filter(QuestionOption::getCorrect)
                            .map(QuestionOption::getId)
                            .collect(Collectors.toSet());

            boolean correct = !selectedOptionIds.isEmpty()
                    && selectedOptionIds.equals(correctOptionIds);

            if (correct) {
                obtainedMarks = obtainedMarks.add(
                        paperQuestion.getMarks());
            } else if (paper.getNegativeMarkingEnabled()) {
                obtainedMarks = obtainedMarks.subtract(
                        paperQuestion.getNegativeMarks());
            }
        }

        // Do not allow a negative final score.
        obtainedMarks = obtainedMarks.max(BigDecimal.ZERO);

        EvaluationStatus evaluationStatus =
                manualReviewRequired
                        ? EvaluationStatus.MANUAL_REVIEW
                        : EvaluationStatus.COMPLETED;

        attempt.setObtainedMarks(obtainedMarks);
        attempt.setEvaluationStatus(evaluationStatus);

        // Passing result is finalized only after manual review.
        if (!manualReviewRequired) {
            attempt.setPassed(
                    obtainedMarks.compareTo(paper.getPassingMarks()) >= 0
            );
        } else {
            attempt.setPassed(null);
        }

        attempt.setSubmittedAt(now);

        attempt.setStatus(
                autoSubmitted
                        ? ExamAttemptStatus.AUTO_SUBMITTED
                        : ExamAttemptStatus.SUBMITTED
        );

        ExamAttempt savedAttempt = attemptRepository.save(attempt);

        if (savedAttempt.getEvaluationStatus() == EvaluationStatus.COMPLETED) {
            NotificationRequest notificationRequest = getRequest(savedAttempt);
            notificationService.createNotificationForUser(
                    student.getId(),
                    notificationRequest
            );
        }

        return toSubmitResponse(savedAttempt);
    }

    private SubmitExamResponse toSubmitResponse(
            ExamAttempt attempt) {

        var paper = attempt.getExamPaper();

        return new SubmitExamResponse(
                attempt.getId(),
                paper.getTotalMarks(),
                attempt.getObtainedMarks(),
                paper.getPassingMarks(),
                attempt.getPassed(),
                attempt.getEvaluationStatus(),
                attempt.getStatus(),
                attempt.getSubmittedAt()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public StudentExamResultResponse getStudentResult(
            Long attemptId,
            String studentEmail) {

        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ExamAttemptException("Student not found"));

        ExamAttempt attempt = attemptRepository
                .findByIdAndStudentId(attemptId, student.getId())
                .orElseThrow(() ->
                        new ExamAttemptException("Exam attempt not found"));

        if (attempt.getStatus() != ExamAttemptStatus.SUBMITTED
                && attempt.getStatus() != ExamAttemptStatus.AUTO_SUBMITTED) {

            throw new ExamAttemptException(
                    "Result is not available until examination submission");
        }

        var paper = attempt.getExamPaper();

        BigDecimal percentage = BigDecimal.ZERO;

        if (paper.getTotalMarks().compareTo(BigDecimal.ZERO) > 0) {
            percentage = attempt.getObtainedMarks()
                    .multiply(BigDecimal.valueOf(100))
                    .divide(
                            paper.getTotalMarks(),
                            2,
                            java.math.RoundingMode.HALF_UP
                    );
        }

        return new StudentExamResultResponse(
                attempt.getId(),
                paper.getId(),
                paper.getTitle(),
                paper.getTotalMarks(),
                attempt.getObtainedMarks(),
                paper.getPassingMarks(),
                percentage,
                attempt.getPassed(),
                attempt.getEvaluationStatus().name(),
                attempt.getStatus().name(),
                attempt.getStartedAt(),
                attempt.getSubmittedAt()
        );
    }
    @Transactional
    public void autoSubmitExpiredAttempt(Long attemptId) {

        ExamAttempt attempt = attemptRepository
                .findByIdForUpdate(attemptId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Exam attempt not found"));

        if (attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS) {
            return;
        }

        if (attempt.getExpiresAt().isAfter(LocalDateTime.now())) {
            return;
        }

        // Reuse your existing evaluation logic.
        evaluateAndSubmit(attempt, ExamAttemptStatus.AUTO_SUBMITTED);
    }


    private void evaluateAndSubmit(
            ExamAttempt attempt,
            ExamAttemptStatus submissionStatus) {

        BigDecimal obtainedMarks = BigDecimal.ZERO;
        boolean requiresManualReview = false;

        ExamPaper paper = attempt.getExamPaper();

        List<ExamPaperQuestion> paperQuestions =
                examPaperQuestionRepository.findByExamPaperId(
                        paper.getId());

        List<ExamAttemptAnswer> answers =
                answerRepository.findByAttemptId(attempt.getId());

        Map<Long, ExamAttemptAnswer> answerMap = answers.stream()
                .collect(Collectors.toMap(
                        answer -> answer.getQuestion().getId(),
                        Function.identity()
                ));

        for (ExamPaperQuestion paperQuestion : paperQuestions) {

            Question question = paperQuestion.getQuestion();

            ExamAttemptAnswer answer =
                    answerMap.get(question.getId());

            // Unanswered questions receive zero marks.
            if (answer == null) {
                continue;
            }

            QuestionType questionType = question.getQuestionType();

            // Numerical and descriptive answers require manual evaluation.
            if (questionType == QuestionType.NUMERICAL
                    || questionType == QuestionType.DESCRIPTIVE) {

                boolean hasTextAnswer =
                        answer.getAnswerText() != null
                                && !answer.getAnswerText().isBlank();

                if (hasTextAnswer) {
                    requiresManualReview = true;
                }

                continue;
            }

            Set<Long> selectedOptionIds =
                    answer.getSelectedOptions().stream()
                            .map(selected ->
                                    selected.getOption().getId())
                            .collect(Collectors.toSet());

            Set<Long> correctOptionIds =
                    question.getOptions().stream()
                            .filter(QuestionOption::getCorrect)
                            .map(QuestionOption::getId)
                            .collect(Collectors.toSet());

            boolean isCorrect =
                    !selectedOptionIds.isEmpty()
                            && selectedOptionIds.equals(correctOptionIds);

            if (isCorrect) {

                obtainedMarks = obtainedMarks.add(
                        paperQuestion.getMarks());

            } else if (Boolean.TRUE.equals(
                    paper.getNegativeMarkingEnabled())) {

                obtainedMarks = obtainedMarks.subtract(
                        paperQuestion.getNegativeMarks());
            }
        }

        // Final score cannot be negative.
        obtainedMarks = obtainedMarks.max(BigDecimal.ZERO);

        EvaluationStatus evaluationStatus =
                requiresManualReview
                        ? EvaluationStatus.MANUAL_REVIEW
                        : EvaluationStatus.COMPLETED;

        attempt.setObtainedMarks(obtainedMarks);
        attempt.setEvaluationStatus(evaluationStatus);
        attempt.setStatus(submissionStatus);
        attempt.setSubmittedAt(LocalDateTime.now());

        // Finalize pass/fail only after manual evaluation is complete.
        if (!requiresManualReview) {

            attempt.setPassed(
                    obtainedMarks.compareTo(paper.getPassingMarks()) >= 0);

        } else {

            attempt.setPassed(null);
        }

        ExamAttempt savedAttempt = attemptRepository.save(attempt);

        if (savedAttempt.getEvaluationStatus() == EvaluationStatus.COMPLETED) {
            NotificationRequest notificationRequest = getRequest(savedAttempt);
            notificationService.createNotificationForUser(
                    savedAttempt.getStudent().getId(),
                    notificationRequest
            );
        }
    }

    private static NotificationRequest getRequest(ExamAttempt savedAttempt) {
        NotificationRequest notificationRequest = new NotificationRequest();

        notificationRequest.setTitle("Exam Result Published");

        notificationRequest.setMessage(
                "Your result for "
                        + savedAttempt.getExamPaper().getTitle()
                        + " is now available."
        );

        notificationRequest.setNotificationType(
                NotificationType.RESULT_PUBLISHED
        );

        notificationRequest.setReferenceId(savedAttempt.getId());

        notificationRequest.setReferenceType("EXAM_RESULT");
        return notificationRequest;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExamAnswerReviewResponse> getAnswerReview(
            Long attemptId,
            String studentEmail) {

        // 1. Find the logged-in student
        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student not found"));

        // 2. Find the attempt belonging to this student
        ExamAttempt attempt = attemptRepository
                .findByIdAndStudentId(attemptId, student.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Exam attempt not found"));

        // 3. Review is available only after submission
        if (attempt.getStatus() != ExamAttemptStatus.SUBMITTED
                && attempt.getStatus() != ExamAttemptStatus.AUTO_SUBMITTED) {

            throw new ExamAttemptException(
                    "Answer review is available only after exam submission");
        }

        // 4. Fetch questions in examination order
        List<ExamPaperQuestion> paperQuestions =
                examPaperQuestionRepository.findByExamPaperId(
                        attempt.getExamPaper().getId());

        paperQuestions = paperQuestions.stream()
                .sorted(Comparator.comparing(
                        ExamPaperQuestion::getQuestionOrder))
                .toList();

        // 5. Fetch saved answers
        List<ExamAttemptAnswer> answers =
                answerRepository.findByAttemptId(attemptId);

        Map<Long, ExamAttemptAnswer> answerMap =
                answers.stream().collect(Collectors.toMap(
                        answer -> answer.getQuestion().getId(),
                        Function.identity()
                ));

        List<ExamAnswerReviewResponse> response = new ArrayList<>();

        int questionNumber = 1;

        for (ExamPaperQuestion paperQuestion : paperQuestions) {

            Question question = paperQuestion.getQuestion();

            Long questionId = question.getId();

            ExamAttemptAnswer answer = answerMap.get(questionId);

            // 6. Determine answer status
            QuestionAttemptStatus status;

            if (answer == null) {
                status = QuestionAttemptStatus.NOT_VISITED;
            } else {
                boolean hasSelectedOptions =
                        answer.getSelectedOptions() != null
                                && !answer.getSelectedOptions().isEmpty();

                boolean hasTextAnswer =
                        answer.getAnswerText() != null
                                && !answer.getAnswerText().isBlank();

                status = hasSelectedOptions || hasTextAnswer
                        ? QuestionAttemptStatus.ANSWERED
                        : QuestionAttemptStatus.NOT_ANSWERED;
            }

            // 7. Student-selected options
            List<ExamAnswerReviewResponse.ExamAnswerReviewOptionResponse>
                    selectedOptions = answer == null
                    ? List.of()
                    : answer.getSelectedOptions().stream()
                    .map(selected -> selected.getOption())
                    .sorted(Comparator.comparing(
                            QuestionOption::getDisplayOrder))
                    .map(option ->
                            new ExamAnswerReviewResponse
                                    .ExamAnswerReviewOptionResponse(
                                    option.getId(),
                                    option.getOptionText(),
                                    option.getDisplayOrder()
                            ))
                    .toList();

            // 8. Correct options
            List<ExamAnswerReviewResponse.ExamAnswerReviewOptionResponse>
                    correctOptions = question.getOptions().stream()
                    .filter(option ->
                            Boolean.TRUE.equals(option.getCorrect()))
                    .sorted(Comparator.comparing(
                            QuestionOption::getDisplayOrder))
                    .map(option ->
                            new ExamAnswerReviewResponse
                                    .ExamAnswerReviewOptionResponse(
                                    option.getId(),
                                    option.getOptionText(),
                                    option.getDisplayOrder()
                            ))
                    .toList();

            String answerText = answer == null
                    ? null
                    : answer.getAnswerText();

            BigDecimal marks = paperQuestion.getMarks();

            Boolean correct = null;
            BigDecimal obtainedMarks = null;

            // 9. Evaluate objective questions
            QuestionType questionType = question.getQuestionType();

            boolean manualEvaluationRequired =
                    questionType == QuestionType.NUMERICAL
                            || questionType == QuestionType.DESCRIPTIVE;

            if (manualEvaluationRequired) {

                // Manual evaluation is not yet completed.
                if (attempt.getEvaluationStatus()
                        != EvaluationStatus.COMPLETED) {

                    correct = null;
                    obtainedMarks = null;

                } else {
                    // Do not infer manual evaluation results
                    // from the student's text answer.
                    correct = null;
                    obtainedMarks = null;
                }

            } else {

                Set<Long> selectedOptionIds =
                        selectedOptions.stream()
                                .map(ExamAnswerReviewResponse
                                        .ExamAnswerReviewOptionResponse::optionId)
                                .collect(Collectors.toSet());

                Set<Long> correctOptionIds =
                        correctOptions.stream()
                                .map(ExamAnswerReviewResponse
                                        .ExamAnswerReviewOptionResponse::optionId)
                                .collect(Collectors.toSet());

                correct = !selectedOptionIds.isEmpty()
                        && selectedOptionIds.equals(correctOptionIds);

                if (Boolean.TRUE.equals(correct)) {

                    obtainedMarks = marks;

                }else if (Boolean.TRUE.equals(
                        attempt.getExamPaper().getNegativeMarkingEnabled())) {

                    obtainedMarks = question.getNegativeMarks() != null
                            ? question.getNegativeMarks().negate()
                            : BigDecimal.ZERO;

                } else {
                    obtainedMarks = BigDecimal.ZERO;
                }
            }

            // 10. Add review response
            response.add(new ExamAnswerReviewResponse(
                    questionId,
                    questionNumber++,
                    question.getQuestionText(),
                    questionType.name(),
                    status,
                    selectedOptions,
                    correctOptions,
                    answerText,
                    correct,
                    marks,
                    obtainedMarks,
                    question.getExplanation()
            ));
        }

        return response;
    }


    @Transactional(readOnly = true)
    public ExamAttemptResumeResponse resumeExam(
            Long attemptId,
            String studentEmail) {

        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student not found"));

        ExamAttempt attempt = attemptRepository
                .findByIdAndStudentId(attemptId, student.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Exam attempt not found"));

        if (attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "This exam attempt cannot be resumed. Current status: "
                            + attempt.getStatus());
        }

        LocalDateTime now = LocalDateTime.now();

        if (!attempt.getExpiresAt().isAfter(now)) {
            throw new IllegalStateException(
                    "Exam time has expired. Please check your exam result.");
        }

        long remainingSeconds =
                Duration.between(now, attempt.getExpiresAt()).getSeconds();

        ExamPaper paper = attempt.getExamPaper();

        return new ExamAttemptResumeResponse(
                attempt.getId(),
                paper.getId(),
                paper.getTitle(),
                attempt.getStatus().name(),
                attempt.getStartedAt(),
                attempt.getExpiresAt(),
                remainingSeconds,
                "Exam attempt resumed successfully"
        );
    }

    @Transactional(readOnly = true)
    public ExamRemainingTimeResponse getRemainingTime(
            Long attemptId,
            String studentEmail) {

        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student not found"));

        ExamAttempt attempt = attemptRepository
                .findByIdAndStudentId(attemptId, student.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Exam attempt not found"));

        if (attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "This exam attempt is no longer active."
            );
        }

        LocalDateTime now = LocalDateTime.now();

        long remainingSeconds = Math.max(
                0,
                Duration.between(now, attempt.getExpiresAt()).getSeconds()
        );

        return new ExamRemainingTimeResponse(
                attempt.getId(),
                remainingSeconds,
                attempt.getExpiresAt(),
                attempt.getStatus().name()
        );
    }

    @Transactional
    public void markQuestionVisited(
            Long attemptId,
            Long questionId,
            String studentEmail) {

        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student not found"));

        ExamAttempt attempt = attemptRepository
                .findByIdAndStudentId(attemptId, student.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Exam attempt not found"));

        validateActiveAttempt(attempt);

        boolean questionBelongsToPaper =
                examPaperQuestionRepository
                        .existsByExamPaperIdAndQuestionId(
                                attempt.getExamPaper().getId(),
                                questionId
                        );

        if (!questionBelongsToPaper) {
            throw new ResourceNotFoundException(
                    "Question does not belong to this exam"
            );
        }

        ExamAttemptAnswer answer = answerRepository
                .findByAttemptIdAndQuestionId(attemptId, questionId)
                .orElseGet(() -> {
                    ExamAttemptAnswer newAnswer = new ExamAttemptAnswer();
                    newAnswer.setAttempt(attempt);

                    Question question = questionRepository.findById(questionId)
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Question not found"));

                    newAnswer.setQuestion(question);
                    return newAnswer;
                });

        answer.setVisited(true);

        answerRepository.save(answer);
    }
    private void validateActiveAttempt(ExamAttempt attempt) {

        if (attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "This exam attempt is no longer active."
            );
        }

        if (!attempt.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new IllegalStateException(
                    "Exam time has expired."
            );
        }
    }
    @Transactional(readOnly = true)
    public List<ExamQuestionNavigationResponse> getQuestionNavigation(
            Long attemptId,
            String studentEmail) {

        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student not found"));

        ExamAttempt attempt = attemptRepository
                .findByIdAndStudentId(attemptId, student.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Exam attempt not found"));

        List<ExamPaperQuestion> paperQuestions =
                examPaperQuestionRepository.findByExamPaperId(
                        attempt.getExamPaper().getId());

        List<ExamAttemptAnswer> answers =
                answerRepository.findByAttemptId(attemptId);

        Map<Long, ExamAttemptAnswer> answerMap = answers.stream()
                .collect(Collectors.toMap(
                        answer -> answer.getQuestion().getId(),
                        Function.identity()
                ));

        List<ExamQuestionNavigationResponse> response = new ArrayList<>();

        int questionNumber = 1;

        for (ExamPaperQuestion paperQuestion : paperQuestions) {

            Long questionId = paperQuestion.getQuestion().getId();

            ExamAttemptAnswer answer = answerMap.get(questionId);

            boolean visited = answer != null
                    && Boolean.TRUE.equals(answer.getVisited());

            boolean markedForReview = answer != null
                    && Boolean.TRUE.equals(answer.getMarkedForReview());

            boolean hasSelectedOptions = answer != null
                    && answer.getSelectedOptions() != null
                    && !answer.getSelectedOptions().isEmpty();

            boolean hasTextAnswer = answer != null
                    && answer.getAnswerText() != null
                    && !answer.getAnswerText().isBlank();

            boolean answered = hasSelectedOptions || hasTextAnswer;

            QuestionNavigationStatus status;

            if (!visited) {
                status = QuestionNavigationStatus.NOT_VISITED;
            } else if (answered && markedForReview) {
                status = QuestionNavigationStatus.ANSWERED_AND_MARKED_FOR_REVIEW;
            } else if (answered) {
                status = QuestionNavigationStatus.ANSWERED;
            } else if (markedForReview) {
                status = QuestionNavigationStatus.MARKED_FOR_REVIEW;
            } else {
                status = QuestionNavigationStatus.NOT_ANSWERED;
            }

            response.add(new ExamQuestionNavigationResponse(
                    questionId,
                    questionNumber++,
                    status,
                    answered,
                    visited,
                    markedForReview
            ));
        }

        return response;
    }

    @Transactional
    public void markQuestionForReview(
            Long attemptId,
            Long questionId,
            String studentEmail,
            Boolean markedForReview) {

        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student not found"));

        ExamAttempt attempt = attemptRepository
                .findByIdAndStudentId(attemptId, student.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Exam attempt not found"));

        if (attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "This exam attempt is no longer active.");
        }

        if (!attempt.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new IllegalStateException(
                    "Exam time has expired.");
        }

        ExamAttemptAnswer answer = answerRepository
                .findByAttemptIdAndQuestionId(attemptId, questionId)
                .orElseGet(() -> {
                    ExamAttemptAnswer newAnswer = new ExamAttemptAnswer();
                    newAnswer.setAttempt(attempt);
                    newAnswer.setQuestion(
                            questionRepository.findById(questionId)
                                    .orElseThrow(() ->
                                            new ResourceNotFoundException(
                                                    "Question not found"))
                    );
                    return newAnswer;
                });

        answer.setMarkedForReview(markedForReview);

        answerRepository.save(answer);
    }

    @Transactional(readOnly = true)
    public ExamSubmissionSummaryResponse getSubmissionSummary(
            Long attemptId,
            String studentEmail) {

        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student not found"));

        ExamAttempt attempt = attemptRepository
                .findByIdAndStudentId(attemptId, student.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Exam attempt not found"));

        if (attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "This exam attempt is no longer active.");
        }

        List<ExamQuestionNavigationResponse> questions =
                getQuestionNavigation(attemptId, studentEmail);

        int total = questions.size();

        int answered = (int) questions.stream()
                .filter(q -> Boolean.TRUE.equals(q.answered()))
                .count();

        int marked = (int) questions.stream()
                .filter(q -> Boolean.TRUE.equals(q.markedForReview()))
                .count();

        int notVisited = (int) questions.stream()
                .filter(q -> !Boolean.TRUE.equals(q.visited()))
                .count();

        int unanswered = total - answered;

        return new ExamSubmissionSummaryResponse(
                attemptId,
                total,
                answered,
                unanswered,
                marked,
                notVisited,
                true
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentExamAttemptSummaryResponse> getStudentAttempts(
            String studentEmail) {

        // Preserve existing API compatibility
        return getStudentAttempts(studentEmail, 0, 1000)
                .getContent();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<StudentExamAttemptSummaryResponse> getStudentAttempts(
            String studentEmail,
            int page,
            int size) {

        // Validate pagination
        if (page < 0) {
            throw new ExamAttemptException(
                    "Page number cannot be negative");
        }

        if (size < 1 || size > 100) {
            throw new ExamAttemptException(
                    "Page size must be between 1 and 100");
        }

        // Find logged-in student
        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Student not found"));

        Pageable pageable = PageRequest.of(page, size);

        // Fetch only completed, submitted attempts
        Page<ExamAttempt> attempts =
                attemptRepository
                        .findByStudentIdAndSubmittedAtIsNotNullAndEvaluationStatusOrderBySubmittedAtDesc(
                                student.getId(),
                                EvaluationStatus.COMPLETED,
                                pageable
                        );

        // Convert entity page into DTO page
        return attempts.map(attempt -> {

            ExamPaper paper = attempt.getExamPaper();

            BigDecimal totalMarks =
                    attempt.getTotalMarks() != null
                            ? attempt.getTotalMarks()
                            : BigDecimal.ZERO;

            BigDecimal obtainedMarks =
                    attempt.getObtainedMarks() != null
                            ? attempt.getObtainedMarks()
                            : BigDecimal.ZERO;

            BigDecimal passingMarks =
                    paper.getPassingMarks() != null
                            ? paper.getPassingMarks()
                            : BigDecimal.ZERO;

            BigDecimal percentage = BigDecimal.ZERO;

            if (totalMarks.compareTo(BigDecimal.ZERO) > 0) {
                percentage = obtainedMarks
                        .multiply(BigDecimal.valueOf(100))
                        .divide(totalMarks, 2, RoundingMode.HALF_UP);
            }

            return new StudentExamAttemptSummaryResponse(
                    attempt.getId(),
                    paper.getId(),
                    paper.getTitle(),
                    attempt.getStatus(),
                    totalMarks,
                    obtainedMarks,
                    passingMarks,
                    percentage,
                    attempt.getPassed(),
                    attempt.getEvaluationStatus(),
                    attempt.getStartedAt(),
                    attempt.getSubmittedAt()
            );
        });
    }


    @Override
    @Transactional(readOnly = true)
    public StudentPerformanceResponse getStudentPerformance(
            String studentEmail) {

        // 1. Find logged-in student
        User student = userRepository.findByEmail(studentEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student not found"));

        Long studentId = student.getId();

        // 2. Total submitted attempts
        long totalAttempts =
                attemptRepository.countByStudentIdAndSubmittedAtIsNotNull(
                        studentId);

        // 3. Passed attempts
        long passedAttempts =
                attemptRepository
                        .countByStudentIdAndSubmittedAtIsNotNullAndEvaluationStatusAndPassedTrue(
                                studentId,
                                EvaluationStatus.COMPLETED);

        // 4. Failed attempts
        long failedAttempts =
                attemptRepository
                        .countByStudentIdAndSubmittedAtIsNotNullAndEvaluationStatusAndPassedFalse(
                                studentId,
                                EvaluationStatus.COMPLETED);

        // 5. Attempts pending manual evaluation
        long pendingEvaluationAttempts =
                attemptRepository
                        .countByStudentIdAndSubmittedAtIsNotNullAndEvaluationStatus(
                                studentId,
                                EvaluationStatus.MANUAL_REVIEW);

        // 6. Average percentage
        BigDecimal averagePercentage =
                attemptRepository.findAveragePercentageByStudentId(
                        studentId,
                        EvaluationStatus.COMPLETED);

        if (averagePercentage == null) {
            averagePercentage = BigDecimal.ZERO;
        } else {
            averagePercentage = averagePercentage.setScale(
                    2, RoundingMode.HALF_UP);
        }

        // 7. Best percentage
        BigDecimal bestPercentage =
                attemptRepository.findBestPercentageByStudentId(
                        studentId,
                        EvaluationStatus.COMPLETED);

        if (bestPercentage == null) {
            bestPercentage = BigDecimal.ZERO;
        } else {
            bestPercentage = bestPercentage.setScale(
                    2, RoundingMode.HALF_UP);
        }

        // 8. Latest five completed results
        List<StudentExamAttemptSummaryResponse> recentResults =
                getStudentAttempts(studentEmail, 0, 5).getContent();

        // 9. Return performance dashboard response
        return new StudentPerformanceResponse(
                totalAttempts,
                passedAttempts,
                failedAttempts,
                pendingEvaluationAttempts,
                averagePercentage,
                bestPercentage,
                recentResults
        );
    }

}
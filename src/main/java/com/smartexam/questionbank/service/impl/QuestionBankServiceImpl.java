
package com.smartexam.questionbank.service.impl;

import com.smartexam.catalogue.entity.Exam;
import com.smartexam.catalogue.entity.ExamLevel;
import com.smartexam.catalogue.entity.Subject;
import com.smartexam.catalogue.repository.ExamRepository;
import com.smartexam.catalogue.repository.ExamLevelRepository;
import com.smartexam.catalogue.repository.SubjectRepository;

import com.smartexam.exampaper.entity.ExamPaper;
import com.smartexam.exampaper.entity.ExamPaperQuestion;
import com.smartexam.exampaper.enums.ExamPaperStatus;
import com.smartexam.exampaper.repository.ExamPaperRepository;
import com.smartexam.exampaper.repository.ExamPaperQuestionRepository;
import com.smartexam.exampaper.service.ExamPaperService;

import com.smartexam.question.entity.Question;
import com.smartexam.question.repository.QuestionRepository;

import com.smartexam.questionbank.dto.request.CreateQuestionBankRequest;
import com.smartexam.questionbank.dto.response.QuestionBankResponse;
import com.smartexam.questionbank.entity.QuestionBank;
import com.smartexam.questionbank.entity.QuestionBankSlot;
import com.smartexam.questionbank.repository.QuestionBankRepository;
import com.smartexam.questionbank.repository.QuestionBankSlotRepository;
import com.smartexam.questionbank.service.QuestionBankService;

import com.smartexam.user.entity.User;
import com.smartexam.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class QuestionBankServiceImpl implements QuestionBankService {

    private static final int MAX_QUESTIONS = 200;
    private static final int QUESTIONS_PER_SLOT = 50;
    private static final int FULL_SLOT_DURATION_MINUTES = 60;

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final QuestionBankRepository questionBankRepository;
    private final QuestionBankSlotRepository questionBankSlotRepository;

    private final ExamPaperRepository examPaperRepository;
    private final ExamPaperQuestionRepository examPaperQuestionRepository;

    private final QuestionRepository questionRepository;

    private final ExamRepository examRepository;
    private final ExamLevelRepository examLevelRepository;
    private final SubjectRepository subjectRepository;

    private final UserRepository userRepository;
    private final ExamPaperService examPaperService;

    // =========================================================
    // GENERATE QUESTION BANK
    // =========================================================

    @Override
    public QuestionBankResponse generateQuestionBank(
            CreateQuestionBankRequest request,
            String adminEmail) {

        validateRequest(request);

        if (adminEmail == null || adminEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Authenticated admin email is required"
            );
        }

        String bankCode = request.code().trim();

        if (questionBankRepository.existsByCode(bankCode)) {
            throw new IllegalArgumentException(
                    "Question bank code already exists: " + bankCode
            );
        }

        // 1. Validate exam
        Exam exam = examRepository.findById(request.examId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Exam not found")
                );

        if (!Boolean.TRUE.equals(exam.getActive())) {
            throw new IllegalArgumentException(
                    "Selected exam is inactive"
            );
        }

        // 2. Validate exam level
        ExamLevel examLevel = examLevelRepository
                .findById(request.examLevelId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Exam level not found")
                );

        if (examLevel.getExamVersion() == null
                || examLevel.getExamVersion().getExam() == null
                || !examLevel.getExamVersion().getExam().getId()
                .equals(exam.getId())) {

            throw new IllegalArgumentException(
                    "Exam level does not belong to selected exam"
            );
        }

        if (!Boolean.TRUE.equals(examLevel.getActive())) {
            throw new IllegalArgumentException(
                    "Selected exam level is inactive"
            );
        }

        // 3. Validate subject
        Subject subject = subjectRepository
                .findById(request.subjectId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Subject not found")
                );

        if (subject.getExamLevel() == null
                || !subject.getExamLevel().getId()
                .equals(examLevel.getId())) {

            throw new IllegalArgumentException(
                    "Subject does not belong to selected exam level"
            );
        }

        if (!Boolean.TRUE.equals(subject.getActive())) {
            throw new IllegalArgumentException(
                    "Selected subject is inactive"
            );
        }

        // 4. Validate administrator
        User admin = userRepository.findByEmail(adminEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException("Admin user not found")
                );

        // 5. Fetch eligible active questions
        List<Question> eligibleQuestions =
                questionRepository
                        .findByExamLevelIdAndSubjectIdAndActiveTrue(
                                examLevel.getId(),
                                subject.getId()
                        );

        if (eligibleQuestions == null || eligibleQuestions.isEmpty()) {
            throw new IllegalArgumentException(
                    "No active questions available for selected subject"
            );
        }

        // 6. Select maximum 200 questions
        int totalQuestions = Math.min(
                eligibleQuestions.size(),
                MAX_QUESTIONS
        );

        // 7. Calculate dynamic slot count
        int totalSlots = (int) Math.ceil(
                (double) totalQuestions / QUESTIONS_PER_SLOT
        );

        // 8. Randomize only once during generation
        List<Question> selectedQuestions =
                new ArrayList<>(eligibleQuestions);

        Collections.shuffle(selectedQuestions);

        selectedQuestions = new ArrayList<>(
                selectedQuestions.subList(0, totalQuestions)
        );

        // 9. Create question bank
        QuestionBank questionBank = QuestionBank.builder()
                .exam(exam)
                .examLevel(examLevel)
                .subject(subject)
                .createdBy(admin)
                .name(request.name().trim())
                .code(bankCode)
                .totalQuestions(totalQuestions)
                .questionsPerSlot(QUESTIONS_PER_SLOT)
                .totalSlots(totalSlots)
                .distributionType("RANDOM")
                .status("GENERATED")
                .build();

        questionBank = questionBankRepository.save(questionBank);

        // 10. Create exam papers and slots
        for (int slotNumber = 1;
             slotNumber <= totalSlots;
             slotNumber++) {

            int startIndex =
                    (slotNumber - 1) * QUESTIONS_PER_SLOT;

            int endIndex = Math.min(
                    startIndex + QUESTIONS_PER_SLOT,
                    totalQuestions
            );

            List<Question> slotQuestions =
                    selectedQuestions.subList(startIndex, endIndex);

            if (slotQuestions.isEmpty()) {
                throw new IllegalStateException(
                        "Cannot create an empty exam slot"
                );
            }

            // Validate question marks
            for (Question question : slotQuestions) {
                if (question.getMarks() == null
                        || question.getMarks().compareTo(ZERO) <= 0) {

                    throw new IllegalArgumentException(
                            "Invalid marks for question ID: "
                                    + question.getId()
                    );
                }

                if (question.getNegativeMarks() == null
                        || question.getNegativeMarks().compareTo(ZERO) < 0) {

                    throw new IllegalArgumentException(
                            "Invalid negative marks for question ID: "
                                    + question.getId()
                    );
                }
            }

            // 11. Calculate total marks
            BigDecimal totalMarks = slotQuestions.stream()
                    .map(Question::getMarks)
                    .reduce(ZERO, BigDecimal::add);

            if (request.passingMarksPerSlot()
                    .compareTo(totalMarks) > 0) {

                throw new IllegalArgumentException(
                        "Passing marks cannot exceed total marks "
                                + "for slot " + slotNumber
                );
            }

            // 12. Negative marking
            boolean negativeMarkingEnabled =
                    slotQuestions.stream().anyMatch(
                            question -> question.getNegativeMarks()
                                    .compareTo(ZERO) > 0
                    );

            // 13. Calculate duration
            int durationMinutes = Math.max(
                    1,
                    (int) Math.ceil(
                            (double) slotQuestions.size()
                                    * FULL_SLOT_DURATION_MINUTES
                                    / QUESTIONS_PER_SLOT
                    )
            );

            // Use the configured passing marks
            BigDecimal passingMarks =
                    request.passingMarksPerSlot();

            // 14. Create draft exam paper
            ExamPaper examPaper = ExamPaper.builder()
                    .exam(exam)
                    .examLevel(examLevel)
                    .title(request.name().trim()
                            + " - Slot " + slotNumber)
                    .description(request.description())
                    .instructions(request.instructions())
                    .durationMinutes(durationMinutes)
                    .totalMarks(totalMarks)
                    .passingMarks(passingMarks)
                    .negativeMarkingEnabled(negativeMarkingEnabled)
                    .status(ExamPaperStatus.DRAFT)
                    .createdBy(admin)
                    .build();

            // 15. Assign questions
            int questionOrder = 1;

            for (Question question : slotQuestions) {

                ExamPaperQuestion mapping =
                        ExamPaperQuestion.builder()
                                .question(question)
                                .questionOrder(questionOrder++)
                                .marks(question.getMarks())
                                .negativeMarks(
                                        negativeMarkingEnabled
                                                ? question.getNegativeMarks()
                                                : ZERO
                                )
                                .build();

                examPaper.addQuestion(mapping);
            }

            // 16. Save paper and mappings
            examPaper = examPaperRepository.save(examPaper);

            if (examPaper.getQuestions().size()
                    != slotQuestions.size()) {

                throw new IllegalStateException(
                        "Question count mismatch for slot " + slotNumber
                );
            }

            // 17. Create bank slot
            QuestionBankSlot slot = QuestionBankSlot.builder()
                    .questionBank(questionBank)
                    .examPaper(examPaper)
                    .slotNumber(slotNumber)
                    .slotName("Slot " + slotNumber)
                    .build();

            questionBankSlotRepository.save(slot);
        }

        // 18. Return generated bank
        return questionBankRepository.findById(questionBank.getId())
                .map(this::mapToResponse)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Generated question bank could not be retrieved"
                        )
                );
    }

    // =========================================================
    // PUBLISH QUESTION BANK
    // =========================================================

    @Override
    public void publishQuestionBank(Long questionBankId) {

        QuestionBank bank = questionBankRepository
                .findById(questionBankId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Question bank not found"
                        )
                );

        if ("PUBLISHED".equalsIgnoreCase(bank.getStatus())) {
            throw new IllegalArgumentException(
                    "Question bank is already published"
            );
        }

        if (!"GENERATED".equalsIgnoreCase(bank.getStatus())) {
            throw new IllegalArgumentException(
                    "Only generated question banks can be published"
            );
        }

        List<QuestionBankSlot> slots =
                questionBankSlotRepository
                        .findByQuestionBankIdOrderBySlotNumberAsc(
                                bank.getId()
                        );

        if (slots == null || slots.isEmpty()) {
            throw new IllegalArgumentException(
                    "Question bank does not contain any slots"
            );
        }

        slots.sort(Comparator.comparing(
                QuestionBankSlot::getSlotNumber
        ));

        if (slots.size() != bank.getTotalSlots()) {
            throw new IllegalArgumentException(
                    "Generated slot count does not match bank configuration"
            );
        }

        int totalAssignedQuestions = 0;

        // FIRST PASS: Validate every slot before publishing anything
        for (int i = 0; i < slots.size(); i++) {

            QuestionBankSlot slot = slots.get(i);

            if (slot.getSlotNumber() == null
                    || slot.getSlotNumber() != i + 1) {

                throw new IllegalArgumentException(
                        "Invalid slot sequence. Expected slot " + (i + 1)
                );
            }

            ExamPaper paper = slot.getExamPaper();

            if (paper == null) {
                throw new IllegalArgumentException(
                        "Exam paper missing for slot " + slot.getSlotNumber()
                );
            }

            if (paper.getStatus() != ExamPaperStatus.DRAFT) {
                throw new IllegalArgumentException(
                        "Slot " + slot.getSlotNumber()
                                + " must have a DRAFT exam paper"
                );
            }

            long questionCount =
                    examPaperQuestionRepository.countByExamPaperId(
                            paper.getId()
                    );

            // Dynamic final slot: 1 to 50 questions
            if (questionCount <= 0
                    || questionCount > bank.getQuestionsPerSlot()) {

                throw new IllegalArgumentException(
                        "Invalid question count for slot "
                                + slot.getSlotNumber()
                );
            }

            totalAssignedQuestions += Math.toIntExact(questionCount);
        }

        // Validate total before publishing individual papers
        if (totalAssignedQuestions != bank.getTotalQuestions()) {
            throw new IllegalArgumentException(
                    "Total assigned questions do not match bank configuration"
            );
        }

        // SECOND PASS: Publish all exam papers
        for (QuestionBankSlot slot : slots) {

            ExamPaper paper = slot.getExamPaper();

            // Reuse existing exam paper validation
            examPaperService.publishExamPaper(paper.getId());
        }

        // THIRD PASS: Publish question bank
        bank.setStatus("PUBLISHED");

        questionBankRepository.save(bank);
    }

    // =========================================================
    // RESPONSE MAPPING
    // =========================================================

    private QuestionBankResponse mapToResponse(QuestionBank bank) {

        List<QuestionBankSlot> slots =
                questionBankSlotRepository
                        .findByQuestionBankIdOrderBySlotNumberAsc(
                                bank.getId()
                        );

        List<QuestionBankResponse.SlotResponse> slotResponses =
                slots.stream()
                        .sorted(Comparator.comparing(
                                QuestionBankSlot::getSlotNumber
                        ))
                        .map(slot -> {

                            ExamPaper paper = slot.getExamPaper();

                            long questionCount =
                                    examPaperQuestionRepository
                                            .countByExamPaperId(paper.getId());

                            return new QuestionBankResponse.SlotResponse(
                                    slot.getId(),
                                    slot.getSlotNumber(),
                                    slot.getSlotName(),
                                    paper.getId(),
                                    paper.getTitle(),
                                    Math.toIntExact(questionCount),
                                    paper.getDurationMinutes()
                            );
                        })
                        .toList();

        return new QuestionBankResponse(
                bank.getId(),
                bank.getExam().getId(),
                bank.getExam().getName(),
                bank.getExamLevel().getId(),
                bank.getExamLevel().getName(),
                bank.getSubject().getId(),
                bank.getSubject().getName(),
                bank.getName(),
                bank.getCode(),
                bank.getTotalQuestions(),
                bank.getQuestionsPerSlot(),
                bank.getTotalSlots(),
                bank.getDistributionType(),
                bank.getStatus(),
                slotResponses,
                bank.getCreatedAt()
        );
    }

    // =========================================================
    // REQUEST VALIDATION
    // =========================================================

    private void validateRequest(CreateQuestionBankRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Question bank request is required"
            );
        }

        if (request.examId() == null
                || request.examLevelId() == null
                || request.subjectId() == null) {

            throw new IllegalArgumentException(
                    "Exam, exam level and subject are required"
            );
        }

        if (request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException(
                    "Question bank name is required"
            );
        }

        if (request.code() == null || request.code().isBlank()) {
            throw new IllegalArgumentException(
                    "Question bank code is required"
            );
        }

        if (request.passingMarksPerSlot() == null
                || request.passingMarksPerSlot()
                .compareTo(ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Valid passing marks per slot are required"
            );
        }
    }
}

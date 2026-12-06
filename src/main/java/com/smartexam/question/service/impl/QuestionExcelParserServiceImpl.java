
package com.smartexam.question.service.impl;

import com.smartexam.catalogue.entity.Topic;
import com.smartexam.catalogue.repository.TopicRepository;
import com.smartexam.question.entity.Question;
import com.smartexam.question.repository.QuestionRepository;
import com.smartexam.question.dto.request.CreateQuestionRequest;
import com.smartexam.question.dto.request.QuestionOptionRequest;
import com.smartexam.question.dto.response.QuestionExcelPreviewResponse;
import com.smartexam.question.enums.QuestionDifficulty;
import com.smartexam.question.enums.QuestionType;
import com.smartexam.question.service.QuestionExcelParserService;

import lombok.RequiredArgsConstructor;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuestionExcelParserServiceImpl
        implements QuestionExcelParserService {

    private final TopicRepository topicRepository;
    private final QuestionRepository questionRepository;

    private static final int MAX_ROWS = 5000;

    private static final String[] HEADERS = {
            "Question Text",
            "Question Type",
            "Difficulty",
            "Option A",
            "Option B",
            "Option C",
            "Option D",
            "Correct Answer",
            "Marks",
            "Negative Marks",
            "Explanation",
            "Language"
    };

    @Override
    public ParseResult preview(
            Long examLevelId,
            Long subjectId,
            Long topicId,
            MultipartFile file) {

        validateInput(examLevelId, subjectId, topicId, file);

        Topic topic = null;

        if (topicId != null) {
            topic = topicRepository.findByIdAndActiveTrue(topicId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Selected topic does not exist or is inactive."
                            )
                    );
        }

        // Load existing questions, including inactive questions.
        Set<String> existingQuestionTexts = new HashSet<>();

        List<Question> existingQuestions = topicId != null
                ? questionRepository.findByTopicId(topicId)
                : questionRepository.findBySubjectId(subjectId);

        for (Question existingQuestion : existingQuestions) {
            existingQuestionTexts.add(
                    normalizeQuestionText(existingQuestion.getQuestionText())
            );
        }

        // Track questions already encountered in this Excel file.
        Set<String> excelQuestionTexts = new HashSet<>();

        List<QuestionExcelPreviewResponse.QuestionExcelRowResult> previewRows =
                new ArrayList<>();

        // Only new and valid questions are added here.
        List<ParsedRow> validQuestions = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {

            if (workbook.getNumberOfSheets() == 0) {
                throw new IllegalArgumentException(
                        "Excel file does not contain any worksheet."
                );
            }

            Sheet sheet = workbook.getSheetAt(0);

            if (sheet.getPhysicalNumberOfRows() == 0) {
                throw new IllegalArgumentException(
                        "Excel file is empty."
                );
            }

            DataFormatter formatter = new DataFormatter();

            FormulaEvaluator evaluator = workbook
                    .getCreationHelper()
                    .createFormulaEvaluator();

            validateHeaders(sheet.getRow(0), formatter, evaluator);

            int totalRows = 0;

            for (int rowIndex = 1;
                 rowIndex <= sheet.getLastRowNum();
                 rowIndex++) {

                Row row = sheet.getRow(rowIndex);

                if (isEmptyRow(row, formatter, evaluator)) {
                    continue;
                }

                totalRows++;

                if (totalRows > MAX_ROWS) {
                    throw new IllegalArgumentException(
                            "Excel file cannot contain more than "
                                    + MAX_ROWS + " questions."
                    );
                }

                int excelRowNumber = rowIndex + 1;

                List<String> errors = new ArrayList<>();

                CreateQuestionRequest request =
                        parseRow(row, formatter, evaluator, errors);

                boolean valid = false;
                boolean duplicate = false;

                String status;

                /*
                 * Duplicate detection is performed only after
                 * normal question validation succeeds.
                 */
                if (request != null && errors.isEmpty()) {

                    String normalizedText =
                            normalizeQuestionText(request.questionText());

                    // Check whether the question already exists in DB.
                    if (existingQuestionTexts.contains(normalizedText)) {

                        duplicate = true;

                    }
                    // Check whether the question was already present
                    // in an earlier valid row of this Excel file.
                    else if (!excelQuestionTexts.add(normalizedText)) {

                        duplicate = true;

                    } else {

                        valid = true;

                        validQuestions.add(
                                new ParsedRow(excelRowNumber, request)
                        );
                    }
                }

                if (duplicate) {
                    status = "DUPLICATE";
                } else if (valid) {
                    status = "VALID";
                } else {
                    status = "INVALID";
                }

                previewRows.add(
                        new QuestionExcelPreviewResponse.QuestionExcelRowResult(
                                excelRowNumber,
                                getCellValue(row, 0, formatter, evaluator),
                                getCellValue(row, 1, formatter, evaluator),
                                getCellValue(row, 2, formatter, evaluator),
                                status,
                                valid,
                                errors
                        )
                );
            }

            if (totalRows == 0) {
                throw new IllegalArgumentException(
                        "Excel file does not contain any question rows."
                );
            }

            int validRows = validQuestions.size();

            int duplicateRows = (int) previewRows.stream()
                    .filter(row -> "DUPLICATE".equals(row.status()))
                    .count();

            int invalidRows = totalRows - validRows - duplicateRows;

            QuestionExcelPreviewResponse preview =
                    new QuestionExcelPreviewResponse(
                            topic != null ? topic.getId() : null,
                            topic != null ? topic.getName(): null,
                            file.getOriginalFilename(),
                            totalRows,
                            validRows,
                            duplicateRows,
                            invalidRows,
                            previewRows
                    );

            return new ParseResult(preview, validQuestions);

        } catch (IOException ex) {

            throw new IllegalArgumentException(
                    "Unable to read Excel file. Please upload a valid .xlsx file.",
                    ex
            );
        }
    }

    /**
     * Makes question comparisons case-insensitive and ignores
     * leading, trailing and repeated whitespace.
     */
    private String normalizeQuestionText(String questionText) {

        if (questionText == null) {
            return "";
        }

        return questionText
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    private void validateInput(
            Long examLevelId,
            Long subjectId,
            Long topicId,
            MultipartFile file) {

        if (examLevelId == null || examLevelId <= 0) {
            throw new IllegalArgumentException("Please select a valid exam level.");
        }

        if (subjectId == null || subjectId <= 0) {
            throw new IllegalArgumentException("Please select a valid subject.");
        }

        if (topicId != null && topicId <= 0) {
            throw new IllegalArgumentException("Please select a valid topic.");
        }
    }

    private void validateHeaders(
            Row headerRow,
            DataFormatter formatter,
            FormulaEvaluator evaluator) {

        if (headerRow == null) {
            throw new IllegalArgumentException(
                    "Excel header row is missing."
            );
        }

        for (int i = 0; i < HEADERS.length; i++) {

            String actualHeader =
                    getCellValue(headerRow, i, formatter, evaluator);

            if (!HEADERS[i].equalsIgnoreCase(actualHeader.trim())) {

                throw new IllegalArgumentException(
                        "Invalid Excel header at column "
                                + (i + 1)
                                + ". Expected: "
                                + HEADERS[i]
                );
            }
        }
    }

    private CreateQuestionRequest parseRow(
            Row row,
            DataFormatter formatter,
            FormulaEvaluator evaluator,
            List<String> errors) {

        String questionText =
                getCellValue(row, 0, formatter, evaluator);

        String questionTypeValue =
                getCellValue(row, 1, formatter, evaluator);

        String difficultyValue =
                getCellValue(row, 2, formatter, evaluator);

        String optionA =
                getCellValue(row, 3, formatter, evaluator);

        String optionB =
                getCellValue(row, 4, formatter, evaluator);

        String optionC =
                getCellValue(row, 5, formatter, evaluator);

        String optionD =
                getCellValue(row, 6, formatter, evaluator);

        String correctAnswer =
                getCellValue(row, 7, formatter, evaluator);

        String marksValue =
                getCellValue(row, 8, formatter, evaluator);

        String negativeMarksValue =
                getCellValue(row, 9, formatter, evaluator);

        String explanation =
                getCellValue(row, 10, formatter, evaluator);

        String language =
                getCellValue(row, 11, formatter, evaluator);

        if (questionText.isBlank()) {
            errors.add("Question Text is required.");
        } else if (questionText.length() > 10000) {
            errors.add("Question Text cannot exceed 10000 characters.");
        }

        QuestionType questionType =
                parseQuestionType(questionTypeValue, errors);

        QuestionDifficulty difficulty =
                parseDifficulty(difficultyValue, errors);

        BigDecimal marks =
                parseDecimal(marksValue, "Marks", true, errors);

        BigDecimal negativeMarks =
                parseDecimal(negativeMarksValue, "Negative Marks", false, errors);

        if (explanation.length() > 10000) {
            errors.add("Explanation cannot exceed 10000 characters.");
        }

        if (language.isBlank()) {
            errors.add("Language is required.");
        } else if (language.length() > 20) {
            errors.add("Language cannot exceed 20 characters.");
        }

        List<String> optionTexts = List.of(
                optionA, optionB, optionC, optionD
        );

        List<QuestionOptionRequest> options = new ArrayList<>();

        for (int i = 0; i < optionTexts.size(); i++) {

            String optionText = optionTexts.get(i);

            if (!optionText.isBlank()) {

                if (optionText.length() > 2000) {
                    errors.add(
                            "Option " + (char) ('A' + i)
                                    + " cannot exceed 2000 characters."
                    );
                }

                options.add(
                        new QuestionOptionRequest(
                                optionText,
                                options.size(),
                                false
                        )
                );
            }
        }

        Set<String> correctLabels = new LinkedHashSet<>();

        if (!correctAnswer.isBlank()) {

            for (String label : correctAnswer
                    .toUpperCase(Locale.ROOT)
                    .split("[,;]")) {

                String normalized = label.trim();

                if (!normalized.matches("[A-D]")) {
                    errors.add(
                            "Correct Answer must contain option labels A, B, C or D."
                    );
                    continue;
                }

                if (!correctLabels.add(normalized)) {
                    errors.add(
                            "Duplicate correct answer label: " + normalized
                    );
                }
            }
        }

        for (String label : correctLabels) {

            int optionIndex = label.charAt(0) - 'A';

            if (optionTexts.get(optionIndex).isBlank()) {
                errors.add(
                        "Correct Answer " + label
                                + " refers to an empty option."
                );
            }
        }

        if (questionType != null) {

            switch (questionType) {

                case SINGLE_CHOICE -> {

                    if (options.size() < 2) {
                        errors.add(
                                "SINGLE_CHOICE requires at least two options."
                        );
                    }

                    if (correctLabels.size() != 1) {
                        errors.add(
                                "SINGLE_CHOICE requires exactly one correct answer."
                        );
                    }
                }

                case MULTIPLE_CHOICE -> {

                    if (options.size() < 2) {
                        errors.add(
                                "MULTIPLE_CHOICE requires at least two options."
                        );
                    }

                    if (correctLabels.isEmpty()) {
                        errors.add(
                                "MULTIPLE_CHOICE requires at least one correct answer."
                        );
                    }
                }

                case TRUE_FALSE -> {

                    if (!"True".equalsIgnoreCase(optionA)
                            || !"False".equalsIgnoreCase(optionB)
                            || !optionC.isBlank()
                            || !optionD.isBlank()) {

                        errors.add(
                                "TRUE_FALSE requires Option A = True and Option B = False. "
                                        + "Options C and D must be empty."
                        );
                    }

                    if (correctLabels.size() != 1) {
                        errors.add(
                                "TRUE_FALSE requires exactly one correct answer."
                        );
                    }
                }

                case NUMERICAL, DESCRIPTIVE -> {

                    if (!options.isEmpty()) {
                        errors.add(
                                questionType
                                        + " questions must not contain options."
                        );
                    }

                    if (!correctLabels.isEmpty()) {
                        errors.add(
                                questionType
                                        + " questions must not contain Correct Answer labels."
                        );
                    }
                }
            }
        }

        if (!errors.isEmpty()) {
            return null;
        }

        List<QuestionOptionRequest> finalOptions =
                new ArrayList<>();

        for (int i = 0; i < optionTexts.size(); i++) {

            String optionText = optionTexts.get(i);

            if (!optionText.isBlank()) {

                String label = String.valueOf((char) ('A' + i));

                finalOptions.add(
                        new QuestionOptionRequest(
                                optionText,
                                finalOptions.size(),
                                correctLabels.contains(label)
                        )
                );
            }
        }

        return new CreateQuestionRequest(
                null,
                null,
                null,
                questionText,
                questionType,
                difficulty,
                marks,
                negativeMarks,
                explanation.isBlank() ? null : explanation,
                language,
                List.copyOf(finalOptions)
        );
    }

    private QuestionType parseQuestionType(
            String value,
            List<String> errors) {

        if (value.isBlank()) {
            errors.add("Question Type is required.");
            return null;
        }

        try {

            return QuestionType.valueOf(
                    value.trim()
                            .toUpperCase(Locale.ROOT)
                            .replace(' ', '_')
                            .replace('-', '_')
            );

        } catch (IllegalArgumentException ex) {

            errors.add(
                    "Invalid Question Type: " + value
                            + ". Allowed: SINGLE_CHOICE, MULTIPLE_CHOICE, "
                            + "TRUE_FALSE, NUMERICAL, DESCRIPTIVE."
            );

            return null;
        }
    }

    private QuestionDifficulty parseDifficulty(
            String value,
            List<String> errors) {

        if (value.isBlank()) {
            errors.add("Difficulty is required.");
            return null;
        }

        try {

            return QuestionDifficulty.valueOf(
                    value.trim().toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException ex) {

            errors.add(
                    "Invalid Difficulty: " + value
                            + ". Allowed: EASY, MEDIUM, HARD."
            );

            return null;
        }
    }

    private BigDecimal parseDecimal(
            String value,
            String fieldName,
            boolean mustBePositive,
            List<String> errors) {

        if (value.isBlank()) {
            errors.add(fieldName + " is required.");
            return null;
        }

        try {

            BigDecimal number = new BigDecimal(value.trim());

            if (mustBePositive && number.compareTo(BigDecimal.ZERO) <= 0) {
                errors.add(fieldName + " must be greater than zero.");
                return null;
            }

            if (!mustBePositive && number.compareTo(BigDecimal.ZERO) < 0) {
                errors.add(fieldName + " cannot be negative.");
                return null;
            }

            if (number.precision() - number.scale() > 6
                    || number.scale() > 2) {

                errors.add(
                        fieldName
                                + " supports up to 6 integer digits and 2 decimal places."
                );

                return null;
            }

            return number;

        } catch (NumberFormatException ex) {

            errors.add(fieldName + " must be a valid number.");
            return null;
        }
    }

    private String getCellValue(
            Row row,
            int columnIndex,
            DataFormatter formatter,
            FormulaEvaluator evaluator) {

        if (row == null) {
            return "";
        }

        Cell cell = row.getCell(
                columnIndex,
                Row.MissingCellPolicy.RETURN_BLANK_AS_NULL
        );

        if (cell == null) {
            return "";
        }

        return formatter.formatCellValue(cell, evaluator).trim();
    }

    private boolean isEmptyRow(
            Row row,
            DataFormatter formatter,
            FormulaEvaluator evaluator) {

        if (row == null) {
            return true;
        }

        for (int i = 0; i < HEADERS.length; i++) {

            if (!getCellValue(row, i, formatter, evaluator).isBlank()) {
                return false;
            }
        }

        return true;
    }
}

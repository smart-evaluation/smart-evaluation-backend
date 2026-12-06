
package com.smartexam.question.service.impl;

import com.smartexam.catalogue.entity.Topic;
import com.smartexam.catalogue.repository.TopicRepository;

import com.smartexam.question.dto.request.CreateQuestionRequest;
import com.smartexam.question.dto.response.QuestionExcelImportResponse;

import com.smartexam.question.service.QuestionExcelBulkUploadService;
import com.smartexam.question.service.QuestionExcelParserService;
import com.smartexam.question.service.QuestionService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class QuestionExcelBulkUploadServiceImpl
        implements QuestionExcelBulkUploadService {

    private final TopicRepository topicRepository;
    private final QuestionExcelParserService questionExcelParserService;
    private final QuestionService questionService;

    @Override
    @Transactional
    public QuestionExcelImportResponse importQuestions(
            Long examLevelId,
            Long subjectId,
            Long topicId,
            MultipartFile file,
            String adminEmail) {

        // 1. Validate required catalogue selections
        if (examLevelId == null || examLevelId <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid exam level."
            );
        }

        if (subjectId == null || subjectId <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid subject."
            );
        }

        // 2. Topic is optional
        Topic topic = null;

        if (topicId != null) {

            if (topicId <= 0) {
                throw new IllegalArgumentException(
                        "Please select a valid topic."
                );
            }

            topic = topicRepository.findByIdAndActiveTrue(topicId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Selected topic does not exist or is inactive."
                            )
                    );

            if (topic.getSubject() == null ||
                    topic.getSubject().getId() == null ||
                    !topic.getSubject().getId().equals(subjectId)) {

                throw new IllegalArgumentException(
                        "Selected topic does not belong to the selected subject."
                );
            }

            if (topic.getSubject().getExamLevel() == null ||
                    topic.getSubject().getExamLevel().getId() == null ||
                    !topic.getSubject().getExamLevel().getId().equals(examLevelId)) {

                throw new IllegalArgumentException(
                        "Selected topic does not belong to the selected exam level."
                );
            }
        }

        // 3. Parse and validate Excel file
        QuestionExcelParserService.ParseResult parseResult =
                questionExcelParserService.preview(
                        examLevelId,
                        subjectId,
                        topicId,
                        file
                );

        var preview = parseResult.preview();

        // 4. Collect genuinely invalid row errors.
        // Duplicate rows are skipped separately and are not failures.
        List<String> errors = new ArrayList<>();

        preview.rows().stream()
                .filter(row -> "INVALID".equals(row.status()))
                .forEach(row -> {

                    String rowErrors = row.errors().isEmpty()
                            ? "Question validation failed."
                            : String.join(", ", row.errors());

                    errors.add(
                            "Excel row "
                                    + row.rowNumber()
                                    + ": "
                                    + rowErrors
                    );
                });

        // 5. Import only valid and non-duplicate questions
        int importedRows = 0;

        for (QuestionExcelParserService.ParsedRow parsedRow
                : parseResult.validQuestions()) {

            CreateQuestionRequest parsedRequest = parsedRow.request();

            // IDs are assigned from the selected topic.
            // The Excel file cannot override these IDs.
            CreateQuestionRequest importRequest =
                    new CreateQuestionRequest(
                            examLevelId,
                            subjectId,
                            topic != null ? topic.getId() : null,
                            parsedRequest.questionText(),
                            parsedRequest.questionType(),
                            parsedRequest.difficulty(),
                            parsedRequest.marks(),
                            parsedRequest.negativeMarks(),
                            parsedRequest.explanation(),
                            parsedRequest.language(),
                            parsedRequest.options()
                    );

            questionService.createQuestion(
                    importRequest,
                    adminEmail
            );

            importedRows++;

            log.debug(
                    "log Imported Excel question from row {} for topic {}",
                    parsedRow.rowNumber(),
                    topicId
            );
        }

        // 6. Import summary
        int skippedDuplicateRows = preview.duplicateRows();
        int failedRows = preview.invalidRows();

        log.info(
                "Excel import completed. Exam Level: {}, Subject: {}, Topic: {}, Total: {}, Imported: {}, Duplicates skipped: {}, Invalid: {}",
                examLevelId,
                subjectId,
                topicId,
                preview.totalRows(),
                importedRows,
                skippedDuplicateRows,
                failedRows
        );
        return new QuestionExcelImportResponse(
                topicId,
                topic != null ? topic.getName() : null,
                preview.totalRows(),
                importedRows,
                skippedDuplicateRows,
                failedRows,
                errors
        );
    }
}

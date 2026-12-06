
package com.smartexam.question.service;

import com.smartexam.question.dto.request.CreateQuestionRequest;
import com.smartexam.question.dto.response.QuestionExcelPreviewResponse;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface QuestionExcelParserService {

    record ParsedRow(
            int rowNumber,
            CreateQuestionRequest request
    ) {}

    record ParseResult(
            QuestionExcelPreviewResponse preview,
            List<ParsedRow> validQuestions
    ) {}

    ParseResult preview(
            Long examLevelId,
            Long subjectId,
            Long topicId,
            MultipartFile file
    );
}

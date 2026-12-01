
package com.smartexam.question.dto.response;

import java.util.List;

public record QuestionExcelPreviewResponse(
        Long topicId,
        String topicName,
        String fileName,
        Integer totalRows,
        Integer validRows,
        Integer duplicateRows,
        Integer invalidRows,
        List<QuestionExcelRowResult> rows
) {
    public record QuestionExcelRowResult(
            Integer rowNumber,
            String questionText,
            String questionType,
            String difficulty,
            String status,
            boolean valid,
            List<String> errors
    ) {}
}

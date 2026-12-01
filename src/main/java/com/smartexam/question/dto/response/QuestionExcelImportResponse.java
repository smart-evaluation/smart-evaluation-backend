
package com.smartexam.question.dto.response;

import java.util.List;

public record QuestionExcelImportResponse(
        Long topicId,
        String topicName,
        Integer totalRows,
        Integer importedRows,
        Integer skippedDuplicateRows,
        Integer failedRows,
        List<String> errors
) {
}

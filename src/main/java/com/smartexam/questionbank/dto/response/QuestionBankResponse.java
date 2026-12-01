
package com.smartexam.questionbank.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record QuestionBankResponse(
        Long id,
        Long examId,
        String examName,
        Long examLevelId,
        String examLevelName,
        Long subjectId,
        String subjectName,
        String name,
        String code,
        Integer totalQuestions,
        Integer questionsPerSlot,
        Integer totalSlots,
        String distributionType,
        String status,
        List<SlotResponse> slots,
        LocalDateTime createdAt
) {
    public record SlotResponse(
            Long slotId,
            Integer slotNumber,
            String slotName,
            Long examPaperId,
            String examPaperTitle,
            Integer questionCount,
            Integer durationMinutes
    ) {}
}

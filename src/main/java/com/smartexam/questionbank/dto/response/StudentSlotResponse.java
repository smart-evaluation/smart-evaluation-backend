package com.smartexam.questionbank.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StudentSlotResponse(
        Long slotId,
        Integer slotNumber,
        String slotName,
        Long examPaperId,
        String examPaperTitle,
        Integer totalQuestions,
        Integer durationMinutes,
        BigDecimal totalMarks,
        BigDecimal passingMarks,
        String status,
        Long attemptId,
        LocalDateTime submittedAt
) {
}
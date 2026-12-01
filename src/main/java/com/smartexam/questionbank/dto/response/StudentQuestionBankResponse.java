package com.smartexam.questionbank.dto.response;

import java.util.List;

public record StudentQuestionBankResponse(
        Long questionBankId,
        String questionBankName,
        String examName,
        String examLevelName,
        String subjectName,
        Integer totalQuestions,
        Integer totalSlots,
        String status,
        List<StudentSlotResponse> slots
) {
}

package com.smartexam.questionbank.dto.request;

import java.math.BigDecimal;

public record CreateQuestionBankRequest(

        Long examId,

        Long examLevelId,

        Long subjectId,

        String name,

        String code,

        String description,

        String instructions,

        BigDecimal passingMarksPerSlot

) {
}

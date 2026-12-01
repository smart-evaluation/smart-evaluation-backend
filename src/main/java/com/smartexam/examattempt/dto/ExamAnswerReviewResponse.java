
package com.smartexam.examattempt.dto;

import com.smartexam.examattempt.entity.QuestionAttemptStatus;

import java.math.BigDecimal;
import java.util.List;

public record ExamAnswerReviewResponse(

        Long questionId,

        Integer questionNumber,

        String questionText,

        String questionType,

        QuestionAttemptStatus status,

        List<ExamAnswerReviewOptionResponse> selectedOptions,

        List<ExamAnswerReviewOptionResponse> correctOptions,

        String answerText,

        Boolean correct,

        BigDecimal marks,

        BigDecimal obtainedMarks,

        String explanation

) {

    public record ExamAnswerReviewOptionResponse(
            Long optionId,
            String optionText,
            Integer displayOrder
    ) {}
}

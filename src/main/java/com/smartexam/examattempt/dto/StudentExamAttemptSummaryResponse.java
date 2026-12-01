
package com.smartexam.examattempt.dto;

import com.smartexam.examattempt.entity.EvaluationStatus;
import com.smartexam.examattempt.entity.ExamAttemptStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StudentExamAttemptSummaryResponse(

        Long attemptId,

        Long examPaperId,

        String examTitle,

        ExamAttemptStatus status,

        BigDecimal totalMarks,

        BigDecimal obtainedMarks,

        BigDecimal passingMarks,

        BigDecimal percentage,

        Boolean passed,

        EvaluationStatus evaluationStatus,

        LocalDateTime startedAt,

        LocalDateTime submittedAt

) {
}

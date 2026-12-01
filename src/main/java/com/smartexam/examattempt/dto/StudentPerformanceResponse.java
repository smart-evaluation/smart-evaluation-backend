
package com.smartexam.examattempt.dto;

import java.math.BigDecimal;
import java.util.List;

public record StudentPerformanceResponse(

        Long totalAttempts,

        Long passedAttempts,

        Long failedAttempts,

        Long pendingEvaluationAttempts,

        BigDecimal averagePercentage,

        BigDecimal bestPercentage,

        List<StudentExamAttemptSummaryResponse> recentResults

) {
}

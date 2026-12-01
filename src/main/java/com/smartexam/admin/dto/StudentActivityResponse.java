
package com.smartexam.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StudentActivityResponse(
        Long studentId,
        String fullName,
        String email,
        Boolean enabled,
        LocalDateTime registeredAt,
        LocalDateTime lastLoginAt,
        Long totalAttempts,
        Long completedExams,
        BigDecimal averageScorePercentage
) {
}


package com.smartexam.questionbank.dto.response;

import java.time.LocalDateTime;

public record StudentEnrollmentResponse(

        Long enrollmentId,
        Long studentId,
        String studentName,
        String studentEmail,
        Long questionBankId,
        String questionBankName,
        String enrollmentStatus,
        LocalDateTime enrolledAt

) {
}

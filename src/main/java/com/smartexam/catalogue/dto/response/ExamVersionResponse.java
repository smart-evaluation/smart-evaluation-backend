
package com.smartexam.catalogue.dto.response;

import java.time.LocalDateTime;

public record ExamVersionResponse(

        Long id,

        Long examId,

        String examName,

        String versionName,

        String versionCode,

        Integer examYear,

        String description,

        Boolean active,

        Integer displayOrder,

        LocalDateTime createdAt,

        LocalDateTime updatedAt

) {
}

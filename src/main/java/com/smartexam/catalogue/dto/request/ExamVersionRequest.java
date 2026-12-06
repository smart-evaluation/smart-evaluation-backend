
package com.smartexam.catalogue.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ExamVersionRequest(

        @NotNull(message = "Exam ID is required")
        Long examId,

        @NotBlank(message = "Version name is required")
        @Size(max = 100, message = "Version name must not exceed 100 characters")
        String versionName,

        @NotBlank(message = "Version code is required")
        @Size(max = 50, message = "Version code must not exceed 50 characters")
        String versionCode,

        @NotNull(message = "Exam year is required")
        @Min(value = 2000, message = "Exam year must be 2000 or later")
        @Max(value = 2100, message = "Exam year must not exceed 2100")
        Integer examYear,

        @Size(max = 1000, message = "Description must not exceed 1000 characters")
        String description,

        Boolean active,

        @Min(value = 0, message = "Display order cannot be negative")
        Integer displayOrder

) {
}


package com.smartexam.catalogue.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateStreamRequest(

        @NotNull(message = "Exam level ID is required")
        @Positive
        Long examLevelId,

        @NotBlank(message = "Stream name is required")
        @Size(max = 100)
        String name,

        @NotBlank(message = "Stream code is required")
        @Size(max = 50)
        String code,

        @Size(max = 500)
        String description,

        Integer displayOrder

) {
}

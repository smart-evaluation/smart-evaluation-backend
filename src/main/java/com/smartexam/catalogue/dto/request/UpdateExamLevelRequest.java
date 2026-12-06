
package com.smartexam.catalogue.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpdateExamLevelRequest(

        @NotBlank(message = "Level name is required")
        @Size(max = 100)
        String name,

        @NotBlank(message = "Level code is required")
        @Size(max = 50)
        String code,

        @Size(max = 500)
        String description,

        @NotNull(message = "Display order is required")
        @PositiveOrZero
        Integer displayOrder

) {
}

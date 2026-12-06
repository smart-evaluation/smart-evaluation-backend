
package com.smartexam.catalogue.dto.request;

import jakarta.validation.constraints.*;

public record ClassSessionRequest(

        @NotBlank(message = "Session name is required")
        @Size(max = 100, message = "Session name cannot exceed 100 characters")
        String name,

        @NotNull(message = "Start class is required")
        @Min(value = 1, message = "Start class must be between 1 and 12")
        @Max(value = 12, message = "Start class must be between 1 and 12")
        Integer startClass,

        @NotNull(message = "End class is required")
        @Min(value = 1, message = "End class must be between 1 and 12")
        @Max(value = 12, message = "End class must be between 1 and 12")
        Integer endClass,

        @NotNull(message = "Display order is required")
        @Min(value = 0, message = "Display order cannot be negative")
        Integer displayOrder

) {}

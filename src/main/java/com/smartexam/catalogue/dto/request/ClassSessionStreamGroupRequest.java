package com.smartexam.catalogue.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ClassSessionStreamGroupRequest(

        @NotNull(message = "Class Session is required")
        @Positive(message = "Class Session ID must be positive")
        Long classSessionId,

        @NotNull(message = "Stream is required")
        @Positive(message = "Stream ID must be positive")
        Long streamId,

        @NotNull(message = "Academic Group is required")
        @Positive(message = "Academic Group ID must be positive")
        Long academicGroupId

) {
}
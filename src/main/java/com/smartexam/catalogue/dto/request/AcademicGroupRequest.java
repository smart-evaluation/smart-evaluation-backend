
package com.smartexam.catalogue.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AcademicGroupRequest(

        @NotNull(message = "Class session is required")
        Long classSessionId,

        @NotBlank(message = "Academic group name is required")
        @Size(max = 100, message = "Group name cannot exceed 100 characters")
        String name,

        @NotNull(message = "Display order is required")
        @Min(value = 1, message = "Display order must be greater than zero")
        Integer displayOrder,

         List<Long>subjectIds

) {
}

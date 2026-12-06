
package com.smartexam.user.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record UpdateEnrollmentAcademicGroupRequest(

        @NotNull
        @Positive
        Long academicGroupId

) {
}

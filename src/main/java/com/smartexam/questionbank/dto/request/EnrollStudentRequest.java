
package com.smartexam.questionbank.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record EnrollStudentRequest(

        @NotBlank(message = "Student email is required")
        @Email(message = "Please provide a valid email address")
        String studentEmail

) {
}

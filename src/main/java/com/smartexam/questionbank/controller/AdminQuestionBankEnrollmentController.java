
package com.smartexam.questionbank.controller;

import com.smartexam.common.response.ApiResponse;
import com.smartexam.questionbank.dto.request.EnrollStudentRequest;
import com.smartexam.questionbank.dto.response.StudentEnrollmentResponse;
import com.smartexam.questionbank.service.StudentEnrollmentService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/question-banks")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminQuestionBankEnrollmentController {

    private final StudentEnrollmentService enrollmentService;

    @PostMapping("/{questionBankId}/enroll")
    public ResponseEntity<ApiResponse<StudentEnrollmentResponse>>
    enrollStudent(
            @PathVariable Long questionBankId,
            @Valid @RequestBody EnrollStudentRequest request) {

        StudentEnrollmentResponse response =
                enrollmentService.enrollStudent(
                        questionBankId,
                        request
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Student enrolled successfully",
                                response
                        )
                );
    }
}

package com.smartexam.questionbank.controller;

import com.smartexam.common.response.ApiResponse;
import com.smartexam.examattempt.dto.StartExamResponse;
import com.smartexam.questionbank.dto.response.StudentQuestionBankResponse;
import com.smartexam.questionbank.service.StudentQuestionBankService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/student/question-banks")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class StudentQuestionBankController {

    private final StudentQuestionBankService studentQuestionBankService;

    // Get all question banks assigned to the logged-in student
    @GetMapping
    public ResponseEntity<ApiResponse<List<StudentQuestionBankResponse>>>
    getMyQuestionBanks(Authentication authentication) {

        List<StudentQuestionBankResponse> response =
                studentQuestionBankService.getMyQuestionBanks(
                        authentication.getName()
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Student question banks retrieved successfully",
                        response
                )
        );
    }

    // Get slots and their availability for a question bank
    @GetMapping("/{questionBankId}/slots")
    public ResponseEntity<ApiResponse<StudentQuestionBankResponse>>
    getQuestionBankSlots(
            @PathVariable Long questionBankId,
            Authentication authentication) {

        StudentQuestionBankResponse response =
                studentQuestionBankService.getQuestionBankSlots(
                        questionBankId,
                        authentication.getName()
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Question bank slots retrieved successfully",
                        response
                )
        );
    }

    // Start or resume an eligible slot
    @PostMapping("/{questionBankId}/slots/{slotId}/start")
    public ResponseEntity<ApiResponse<StartExamResponse>>
    startSlot(
            @PathVariable Long questionBankId,
            @PathVariable Long slotId,
            Authentication authentication) {

        StartExamResponse response =
                studentQuestionBankService.startSlot(
                        questionBankId,
                        slotId,
                        authentication.getName()
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Examination slot started successfully",
                                response
                        )
                );
    }
}
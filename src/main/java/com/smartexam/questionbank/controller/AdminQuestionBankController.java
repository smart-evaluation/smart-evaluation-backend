
package com.smartexam.questionbank.controller;

import com.smartexam.common.response.ApiResponse;
import com.smartexam.questionbank.dto.request.CreateQuestionBankRequest;
import com.smartexam.questionbank.dto.response.QuestionBankResponse;
import com.smartexam.questionbank.service.QuestionBankService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/question-banks")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminQuestionBankController {

    private final QuestionBankService questionBankService;

    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<QuestionBankResponse>> generate(
            @Valid @RequestBody CreateQuestionBankRequest request,
            Authentication authentication
    ) {

        QuestionBankResponse response =
                questionBankService.generateQuestionBank(
                        request,
                        authentication.getName()
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Question bank and four exam slots generated successfully",
                        response
                ));
    }

    @PostMapping("/{questionBankId}/publish")
    public ResponseEntity<ApiResponse<Void>> publishQuestionBank(
            @PathVariable Long questionBankId) {

        questionBankService.publishQuestionBank(questionBankId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Question bank published successfully",
                        null
                )
        );
    }
}

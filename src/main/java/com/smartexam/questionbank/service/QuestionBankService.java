
package com.smartexam.questionbank.service;

import com.smartexam.questionbank.dto.request.CreateQuestionBankRequest;
import com.smartexam.questionbank.dto.response.QuestionBankResponse;

public interface QuestionBankService {

    QuestionBankResponse generateQuestionBank(
            CreateQuestionBankRequest request,
            String adminEmail
    );

    void publishQuestionBank(Long questionBankId);
}

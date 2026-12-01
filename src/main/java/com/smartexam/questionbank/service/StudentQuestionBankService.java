package com.smartexam.questionbank.service;

import com.smartexam.examattempt.dto.StartExamResponse;
import com.smartexam.questionbank.dto.response.StudentQuestionBankResponse;

import java.util.List;

public interface StudentQuestionBankService {

    List<StudentQuestionBankResponse> getMyQuestionBanks(
            String studentEmail
    );

    StudentQuestionBankResponse getQuestionBankSlots(
            Long questionBankId,
            String studentEmail
    );

    StartExamResponse startSlot(
            Long questionBankId,
            Long slotId,
            String studentEmail
    );
}
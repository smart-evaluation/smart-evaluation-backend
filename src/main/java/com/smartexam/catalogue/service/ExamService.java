package com.smartexam.catalogue.service;

import com.smartexam.catalogue.dto.request.CreateExamRequest;
import com.smartexam.catalogue.dto.request.UpdateExamRequest;
import com.smartexam.catalogue.dto.response.ExamResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ExamService {

    ExamResponse createExam(CreateExamRequest request);

    List<ExamResponse> getExamsByCategory(Long categoryId);

    ExamResponse getExamById(Long id);

    Page<ExamResponse> getAdminExams(
            String search,
            Long categoryId,
            Boolean active,
            Pageable pageable
    );

    ExamResponse updateExam(Long id, UpdateExamRequest request);

    void activateExam(Long id);

    void deactivateExam(Long id);
}
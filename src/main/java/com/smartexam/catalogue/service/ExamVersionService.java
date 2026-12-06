
package com.smartexam.catalogue.service;

import com.smartexam.catalogue.dto.request.ExamVersionRequest;
import com.smartexam.catalogue.dto.response.ExamVersionResponse;

import java.util.List;

public interface ExamVersionService {

    ExamVersionResponse createExamVersion(
            ExamVersionRequest request
    );

    List<ExamVersionResponse> getAllExamVersions();

    List<ExamVersionResponse> getExamVersionsByExam(
            Long examId
    );

    ExamVersionResponse getExamVersionById(
            Long id
    );

    ExamVersionResponse updateExamVersion(
            Long id,
            ExamVersionRequest request
    );

    void deleteExamVersion(
            Long id
    );
}

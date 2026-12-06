
package com.smartexam.question.service;

import com.smartexam.question.dto.response.QuestionExcelImportResponse;
import org.springframework.web.multipart.MultipartFile;

public interface QuestionExcelBulkUploadService {

    QuestionExcelImportResponse importQuestions(
            Long examLevelId,
            Long subjectId,
            Long topicId,
            MultipartFile file,
            String adminEmail
    );
}

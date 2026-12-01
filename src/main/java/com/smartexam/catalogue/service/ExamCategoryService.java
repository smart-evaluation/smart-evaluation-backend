package com.smartexam.catalogue.service;

import com.smartexam.catalogue.dto.request.CreateExamCategoryRequest;
import com.smartexam.catalogue.dto.request.UpdateExamCategoryRequest;
import com.smartexam.catalogue.dto.response.ExamCategoryResponse;

import java.util.List;

public interface ExamCategoryService {

    ExamCategoryResponse createCategory(CreateExamCategoryRequest request);

    List<ExamCategoryResponse> getAllCategories();

    List<ExamCategoryResponse> getActiveCategories();

    ExamCategoryResponse getCategoryById(Long id);

    ExamCategoryResponse updateCategory(
            Long id,
            UpdateExamCategoryRequest request);

    void activateCategory(Long id);

    void deactivateCategory(Long id);
}

package com.smartexam.catalogue.service.impl;

import com.smartexam.catalogue.dto.request.CreateExamLevelRequest;
import com.smartexam.catalogue.dto.request.UpdateExamLevelRequest;
import com.smartexam.catalogue.dto.response.ExamLevelResponse;
import com.smartexam.catalogue.entity.ExamLevel;
import com.smartexam.catalogue.exception.*;
import com.smartexam.catalogue.repository.*;
import com.smartexam.catalogue.service.ExamLevelService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ExamLevelServiceImpl implements ExamLevelService {

    private final ExamLevelRepository levelRepository;
    private final ExamVersionRepository examVersionRepository;

    public ExamLevelServiceImpl(
            ExamLevelRepository levelRepository,
            ExamVersionRepository examVersionRepository) {

        this.levelRepository = levelRepository;
        this.examVersionRepository = examVersionRepository;
    }

    @Override
    public ExamLevelResponse createExamLevel(
            CreateExamLevelRequest request) {

        var examVersion = examVersionRepository
                .findById(request.examVersionId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Exam Version not found: "
                                + request.examVersionId()));

        if (!Boolean.TRUE.equals(examVersion.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot add level to inactive exam version");
        }

        if (!Boolean.TRUE.equals(examVersion.getExam().getActive())) {
            throw new IllegalArgumentException(
                    "Cannot add level to inactive exam");
        }

        String code = request.code()
                .trim()
                .toUpperCase();

        if (levelRepository.existsByExamVersion_IdAndCode(
                request.examVersionId(), code)) {

            throw new DuplicateResourceException(
                    "Exam level code already exists: " + code);
        }

        ExamLevel level = ExamLevel.builder()
                .examVersion(examVersion)
                .name(request.name().trim())
                .code(code)
                .description(request.description())
                .displayOrder(request.displayOrder() == null
                        ? 0 : request.displayOrder())
                .active(true)
                .build();

        return map(levelRepository.save(level));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExamLevelResponse> getLevelsByExamVersion(
            Long examVersionId){

        if (!examVersionRepository.existsById(examVersionId)) {
            throw new ResourceNotFoundException(
                    "Exam Version not found: " + examVersionId);
        }

        return levelRepository
                .findByExamVersion_IdAndActiveTrueOrderByDisplayOrderAsc(
                        examVersionId)
                .stream()
                .map(this::map)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ExamLevelResponse getLevelById(Long id) {

        ExamLevel level = levelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Exam level not found: " + id));

        return map(level);
    }

    private ExamLevelResponse map(ExamLevel level) {

        var examVersion = level.getExamVersion();
        var exam = examVersion.getExam();

        return new ExamLevelResponse(
                level.getId(),
                examVersion.getId(),
                examVersion.getVersionName(),
                exam.getId(),
                exam.getName(),
                level.getName(),
                level.getCode(),
                level.getDescription(),
                level.getActive(),
                level.getDisplayOrder(),
                level.getCreatedAt()
        );
    }

    @Override
    public ExamLevelResponse updateExamLevel(
            Long id,
            UpdateExamLevelRequest request) {

        ExamLevel level = levelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Exam level not found: " + id));

        String code = request.code()
                .trim()
                .toUpperCase();

        Long examVersionId = level.getExamVersion().getId();

        boolean duplicateCode =
                levelRepository.existsByExamVersion_IdAndCodeAndIdNot(
                        examVersionId,
                        code,
                        id);

        if (duplicateCode) {
            throw new DuplicateResourceException(
                    "Exam level code already exists: " + code);
        }

        level.setName(request.name().trim());
        level.setCode(code);
        level.setDescription(request.description());
        level.setDisplayOrder(request.displayOrder());

        return map(levelRepository.save(level));
    }
}

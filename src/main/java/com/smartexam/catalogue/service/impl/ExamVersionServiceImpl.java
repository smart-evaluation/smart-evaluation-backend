
package com.smartexam.catalogue.service.impl;

import com.smartexam.catalogue.dto.request.ExamVersionRequest;
import com.smartexam.catalogue.dto.response.ExamVersionResponse;
import com.smartexam.catalogue.entity.Exam;
import com.smartexam.catalogue.entity.ExamVersion;
import com.smartexam.catalogue.exception.DuplicateResourceException;
import com.smartexam.catalogue.exception.ResourceNotFoundException;
import com.smartexam.catalogue.repository.ExamRepository;
import com.smartexam.catalogue.repository.ExamVersionRepository;
import com.smartexam.catalogue.service.ExamVersionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ExamVersionServiceImpl implements ExamVersionService {

    private final ExamVersionRepository examVersionRepository;
    private final ExamRepository examRepository;

    @Override
    public ExamVersionResponse createExamVersion(
            ExamVersionRequest request) {

        Exam exam = getActiveExam(request.examId());

        String versionCode = normalizeCode(request.versionCode());

        if (examVersionRepository.existsByExamIdAndVersionCode(
                exam.getId(), versionCode)) {

            throw new DuplicateResourceException(
                    "Exam version code already exists: " + versionCode);
        }

        ExamVersion examVersion = ExamVersion.builder()
                .exam(exam)
                .versionName(request.versionName().trim())
                .versionCode(versionCode)
                .examYear(request.examYear())
                .description(request.description())
                .active(request.active() == null
                        ? true
                        : request.active())
                .displayOrder(request.displayOrder() == null
                        ? 0
                        : request.displayOrder())
                .build();

        return map(examVersionRepository.save(examVersion));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExamVersionResponse> getAllExamVersions() {

        return examVersionRepository.findAll()
                .stream()
                .map(this::map)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExamVersionResponse> getExamVersionsByExam(
            Long examId) {

        if (!examRepository.existsById(examId)) {
            throw new ResourceNotFoundException(
                    "Exam not found: " + examId);
        }

        return examVersionRepository
                .findByExamIdOrderByExamYearDesc(examId)
                .stream()
                .map(this::map)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ExamVersionResponse getExamVersionById(Long id) {

        ExamVersion examVersion = examVersionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Exam version not found: " + id));

        return map(examVersion);
    }

    @Override
    public ExamVersionResponse updateExamVersion(
            Long id,
            ExamVersionRequest request) {

        ExamVersion examVersion = examVersionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Exam version not found: " + id));

        Exam exam = getActiveExam(request.examId());

        String versionCode = normalizeCode(request.versionCode());

        var existingVersion =
                examVersionRepository.findByExamIdAndVersionCode(
                        exam.getId(), versionCode);

        if (existingVersion.isPresent()
                && !existingVersion.get().getId().equals(id)) {

            throw new DuplicateResourceException(
                    "Exam version code already exists: " + versionCode);
        }

        examVersion.setExam(exam);
        examVersion.setVersionName(request.versionName().trim());
        examVersion.setVersionCode(versionCode);
        examVersion.setExamYear(request.examYear());
        examVersion.setDescription(request.description());

        if (request.active() != null) {
            examVersion.setActive(request.active());
        }

        if (request.displayOrder() != null) {
            examVersion.setDisplayOrder(request.displayOrder());
        }

        return map(examVersionRepository.save(examVersion));
    }

    @Override
    public void deleteExamVersion(Long id) {

        ExamVersion examVersion = examVersionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Exam version not found: " + id));

        examVersion.setActive(false);

        examVersionRepository.save(examVersion);
    }

    private Exam getActiveExam(Long examId) {

        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Exam not found: " + examId));

        if (!Boolean.TRUE.equals(exam.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot create or assign a version to an inactive exam");
        }

        return exam;
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase();
    }

    private ExamVersionResponse map(ExamVersion examVersion) {

        return new ExamVersionResponse(
                examVersion.getId(),
                examVersion.getExam().getId(),
                examVersion.getExam().getName(),
                examVersion.getVersionName(),
                examVersion.getVersionCode(),
                examVersion.getExamYear(),
                examVersion.getDescription(),
                examVersion.getActive(),
                examVersion.getDisplayOrder(),
                examVersion.getCreatedAt(),
                examVersion.getUpdatedAt()
        );
    }
}

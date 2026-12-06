
package com.smartexam.catalogue.service.impl;

import com.smartexam.catalogue.dto.request.CreateSubjectRequest;
import com.smartexam.catalogue.dto.response.SubjectResponse;
import com.smartexam.catalogue.entity.Subject;
import com.smartexam.catalogue.exception.*;
import com.smartexam.catalogue.repository.*;
import com.smartexam.catalogue.service.SubjectService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class SubjectServiceImpl implements SubjectService {

    private final SubjectRepository subjectRepository;
    private final ExamLevelRepository levelRepository;
    private final StreamRepository streamRepository;

    public SubjectServiceImpl(
            SubjectRepository subjectRepository,
            ExamLevelRepository levelRepository,
            StreamRepository streamRepository) {

        this.subjectRepository = subjectRepository;
        this.levelRepository = levelRepository;
        this.streamRepository = streamRepository;
    }

    @Override
    public SubjectResponse createSubject(
            CreateSubjectRequest request) {

        var level = levelRepository.findById(request.examLevelId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Exam level not found: " + request.examLevelId()));

        var stream = streamRepository.findById(request.streamId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Stream not found: " + request.streamId()));

        validateLevelActive(level);

        if (!stream.getExamLevel().getId().equals(level.getId())) {
            throw new IllegalArgumentException(
                    "Selected stream does not belong to this exam level");
        }

        if (!Boolean.TRUE.equals(stream.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot assign subject to an inactive stream");
        }

        String code = request.code().trim().toUpperCase();

        if (subjectRepository.existsByExamLevelIdAndCode(
                request.examLevelId(), code)) {
            throw new DuplicateResourceException(
                    "Subject code already exists under this exam level: "
                            + code);
        }

        Subject subject = Subject.builder()
                .examLevel(level)
                .stream(stream)
                .name(request.name().trim())
                .code(code)
                .description(request.description())
                .displayOrder(request.displayOrder() == null
                        ? 0 : request.displayOrder())
                .active(true)
                .build();

        return map(subjectRepository.save(subject));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubjectResponse> getSubjectsByExamLevel(
            Long examLevelId) {

        if (!levelRepository.existsById(examLevelId)) {
            throw new ResourceNotFoundException(
                    "Exam level not found: " + examLevelId);
        }

        return subjectRepository
                .findByExamLevelIdAndActiveTrueOrderByDisplayOrderAsc(
                        examLevelId)
                .stream()
                .map(this::map)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> getSubjectsByStream(Long streamId) {

        if (!streamRepository.existsById(streamId)) {
            throw new ResourceNotFoundException(
                    "Stream not found: " + streamId);
        }

        return subjectRepository
                .findByStreamIdAndActiveTrueOrderByDisplayOrderAsc(
                        streamId)
                .stream()
                .map(this::map)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SubjectResponse getSubjectById(Long id) {

        return map(subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Subject not found: " + id)));
    }

    @Override
    public SubjectResponse updateSubject(
            Long id,
            CreateSubjectRequest request) {

        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Subject not found: " + id));

        var level = levelRepository.findById(request.examLevelId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Exam level not found: " + request.examLevelId()));

        var stream = streamRepository.findById(request.streamId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Stream not found: " + request.streamId()));

        validateLevelActive(level);

        if (!stream.getExamLevel().getId().equals(level.getId())) {
            throw new IllegalArgumentException(
                    "Selected stream does not belong to this exam level");
        }

        if (!Boolean.TRUE.equals(stream.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot assign subject to an inactive stream");
        }

        String code = request.code().trim().toUpperCase();

        var existingSubject =
                subjectRepository.findByExamLevelIdAndCode(
                        request.examLevelId(),
                        code);

        if (existingSubject.isPresent()
                && !existingSubject.get().getId().equals(id)) {

            throw new DuplicateResourceException(
                    "Subject code already exists under this exam level: "
                            + code);
        }

        subject.setExamLevel(level);
        subject.setStream(stream);
        subject.setName(request.name().trim());
        subject.setCode(code);
        subject.setDescription(request.description());
        subject.setDisplayOrder(
                request.displayOrder() == null
                        ? 0
                        : request.displayOrder());

        return map(subjectRepository.save(subject));
    }

    @Override
    public void deleteSubject(Long id) {

        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Subject not found: " + id));

        subject.setActive(false);

        subjectRepository.save(subject);
    }

    private void validateLevelActive(
            com.smartexam.catalogue.entity.ExamLevel level) {

        if (!Boolean.TRUE.equals(level.getActive())
                || !Boolean.TRUE.equals(level.getExamVersion().getExam().getActive())
                || !Boolean.TRUE.equals(
                level.getExamVersion().getExam().getCategory().getActive())) {

            throw new IllegalArgumentException(
                    "Cannot assign subject under an inactive catalogue");
        }
    }

    private SubjectResponse map(Subject subject) {

        return new SubjectResponse(
                subject.getId(),
                subject.getExamLevel().getId(),
                subject.getExamLevel().getName(),
                subject.getStream().getId(),
                subject.getStream().getName(),
                subject.getStream().getCode(),
                subject.getName(),
                subject.getCode(),
                subject.getDescription(),
                subject.getActive(),
                subject.getDisplayOrder(),
                subject.getCreatedAt()
        );
    }
}

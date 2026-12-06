
package com.smartexam.catalogue.service.impl;

import com.smartexam.catalogue.dto.request.AcademicGroupRequest;
import com.smartexam.catalogue.dto.request.AcademicGroupSubjectsRequest;
import com.smartexam.catalogue.dto.response.AcademicGroupResponse;
import com.smartexam.catalogue.dto.response.AcademicGroupSubjectsResponse;
import com.smartexam.catalogue.dto.response.SubjectMappingItemResponse;
import com.smartexam.catalogue.entity.AcademicGroup;
import com.smartexam.catalogue.entity.ClassSession;
import com.smartexam.catalogue.entity.Subject;
import com.smartexam.catalogue.repository.AcademicGroupRepository;
import com.smartexam.catalogue.repository.ClassSessionRepository;
import com.smartexam.catalogue.repository.SubjectRepository;
import com.smartexam.catalogue.service.AcademicGroupService;
import com.smartexam.common.exception.BusinessException;
import com.smartexam.common.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AcademicGroupServiceImpl
        implements AcademicGroupService {

    private final AcademicGroupRepository repository;

    private final ClassSessionRepository classSessionRepository;

    private final SubjectRepository subjectRepository;

    @Override
    public List<AcademicGroupResponse> getActiveAcademicGroups() {

        return repository
                .findByActiveTrueOrderByClassSessionDisplayOrderAscDisplayOrderAsc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<AcademicGroupResponse>
    getActiveAcademicGroupsByClassSession(Long classSessionId) {

        return repository
                .findByClassSessionIdAndActiveTrueOrderByDisplayOrderAsc(
                        classSessionId
                )
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public AcademicGroupResponse create(AcademicGroupRequest request) {

        validateRequest(request);

        ClassSession classSession =
                findClassSession(request.classSessionId());

        String name = request.name().trim();

        if (repository.existsByClassSessionIdAndNameIgnoreCase(
                request.classSessionId(), name)) {

            throw new BusinessException(
                    "Academic group already exists: " + name
            );
        }

        String code = generateGroupCode(
                classSession.getName(),
                name
        );

        if (repository.existsByClassSessionIdAndCodeIgnoreCase(
                request.classSessionId(), code)) {

            throw new BusinessException(
                    "Academic group code already exists: " + code
            );
        }

        AcademicGroup group = new AcademicGroup();

        group.setClassSession(classSession);
        group.setName(name);
        group.setCode(code);
        group.setDisplayOrder(request.displayOrder());
        group.setActive(true);

        AcademicGroup saved = repository.save(group);

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public AcademicGroupResponse update(
            Long id,
            AcademicGroupRequest request) {

        validateRequest(request);

        AcademicGroup group = findGroup(id);

        ClassSession classSession =
                findClassSession(request.classSessionId());

        String name = request.name().trim();

        if (repository.existsByClassSessionIdAndNameIgnoreCaseAndIdNot(
                request.classSessionId(),
                name,
                id)) {

            throw new BusinessException(
                    "Academic group already exists: " + name
            );
        }

        String code = generateGroupCode(
                classSession.getName(),
                name
        );

        if (repository.existsByClassSessionIdAndCodeIgnoreCaseAndIdNot(
                request.classSessionId(),
                code,
                id)) {

            throw new BusinessException(
                    "Academic group code already exists: " + code
            );
        }

        group.setClassSession(classSession);
        group.setName(name);
        group.setCode(code);
        group.setDisplayOrder(request.displayOrder());

        AcademicGroup updated = repository.save(group);

        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public AcademicGroupResponse updateStatus(
            Long id,
            boolean active) {

        AcademicGroup group = findGroup(id);

        if (active && !Boolean.TRUE.equals(
                group.getClassSession().getActive())) {

            throw new BusinessException(
                    "Cannot activate academic group because its class session is inactive"
            );
        }

        group.setActive(active);

        AcademicGroup updated = repository.save(group);

        return mapToResponse(updated);
    }

    private AcademicGroup findGroup(Long id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Academic Group : " + id
                        )
                );
    }

    private ClassSession findClassSession(Long id) {

        return classSessionRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Class Session : " + id
                        )
                );
    }

    private void validateRequest(
            AcademicGroupRequest request) {

        if (request == null) {
            throw new BusinessException(
                    "Academic group request is required"
            );
        }

        if (request.classSessionId() == null) {
            throw new BusinessException(
                    "Class session is required"
            );
        }

        if (request.name() == null
                || request.name().isBlank()) {
            throw new BusinessException(
                    "Academic group name is required"
            );
        }

        if (request.displayOrder() == null
                || request.displayOrder() < 1) {
            throw new BusinessException(
                    "Display order must be greater than zero"
            );
        }
    }

    private AcademicGroupResponse mapToResponse(
            AcademicGroup group) {

        return new AcademicGroupResponse(
                group.getId(),
                group.getClassSession().getId(),
                group.getClassSession().getName(),
                group.getName(),
                group.getCode(),
                group.getDisplayOrder(),
                group.getActive()
        );
    }


    @Override
    @Transactional
    public AcademicGroupSubjectsResponse assignSubjects(
            Long academicGroupId,
            AcademicGroupSubjectsRequest request) {

        if (request == null || request.subjectIds() == null) {
            throw new BusinessException(
                    "Subject IDs are required"
            );
        }

        AcademicGroup group = findGroup(academicGroupId);

        List<Long> subjectIds = request.subjectIds();

        if (subjectIds.stream().anyMatch(Objects::isNull)) {
            throw new BusinessException(
                    "Subject ID cannot be null"
            );
        }

        List<Long> distinctSubjectIds =
                subjectIds.stream()
                        .distinct()
                        .toList();

        if (distinctSubjectIds.size() != subjectIds.size()) {
            throw new BusinessException(
                    "Duplicate subject IDs are not allowed"
            );
        }

        List<Subject> subjects =
                subjectRepository.findAllById(
                        distinctSubjectIds
                );

        if (subjects.size() != distinctSubjectIds.size()) {
            throw new ResourceNotFoundException(
                    "One or more subjects were not found"
            );
        }

        boolean hasInactiveSubject =
                subjects.stream()
                        .anyMatch(subject ->
                                !Boolean.TRUE.equals(
                                        subject.getActive()
                                )
                        );

        if (hasInactiveSubject) {
            throw new BusinessException(
                    "Inactive subjects cannot be assigned"
            );
        }

        // Remove existing bidirectional relationships.
        group.getSubjects().forEach(subject ->
                subject.getAcademicGroups().remove(group)
        );

        group.getSubjects().clear();

        // Assign the selected subjects.
        for (Subject subject : subjects) {
            group.getSubjects().add(subject);
            subject.getAcademicGroups().add(group);
        }

        AcademicGroup savedGroup =
                repository.save(group);

        return mapToSubjectsResponse(savedGroup);
    }

    @Override
    public AcademicGroupSubjectsResponse
    getSubjectsByAcademicGroup(Long academicGroupId) {

        AcademicGroup group = findGroup(academicGroupId);

        return mapToSubjectsResponse(group);
    }

    private AcademicGroupSubjectsResponse
    mapToSubjectsResponse(AcademicGroup group) {

        List<SubjectMappingItemResponse> subjects =
                group.getSubjects()
                        .stream()
                        .sorted(
                                Comparator.comparing(
                                        Subject::getDisplayOrder,
                                        Comparator.nullsLast(
                                                Comparator.naturalOrder()
                                        )
                                )
                        )
                        .map(subject ->
                                new SubjectMappingItemResponse(
                                        subject.getId(),
                                        subject.getName(),
                                        subject.getCode()
                                )
                        )
                        .toList();

        return new AcademicGroupSubjectsResponse(
                group.getId(),
                group.getName(),
                subjects
        );
    }

    private String generateGroupCode(
            String classSessionName,
            String groupName) {

        String combinedName =
                classSessionName + "_" + groupName;

        return combinedName
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
    }

}

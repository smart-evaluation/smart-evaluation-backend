
package com.smartexam.catalogue.service.impl;

import com.smartexam.catalogue.dto.request.ClassSessionStreamGroupRequest;
import com.smartexam.catalogue.dto.response.ClassSessionStreamGroupResponse;
import com.smartexam.catalogue.entity.AcademicGroup;
import com.smartexam.catalogue.entity.ClassSession;
import com.smartexam.catalogue.entity.ClassSessionStreamGroup;
import com.smartexam.catalogue.entity.Stream;
import com.smartexam.catalogue.repository.AcademicGroupRepository;
import com.smartexam.catalogue.repository.ClassSessionExamLevelRepository;
import com.smartexam.catalogue.repository.ClassSessionRepository;
import com.smartexam.catalogue.repository.ClassSessionStreamGroupRepository;
import com.smartexam.catalogue.repository.StreamRepository;
import com.smartexam.catalogue.service.ClassSessionStreamGroupService;
import com.smartexam.common.exception.BusinessException;
import com.smartexam.common.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClassSessionStreamGroupServiceImpl
        implements ClassSessionStreamGroupService {

    private final ClassSessionStreamGroupRepository mappingRepository;
    private final ClassSessionRepository classSessionRepository;
    private final StreamRepository streamRepository;
    private final AcademicGroupRepository academicGroupRepository;
    private final ClassSessionExamLevelRepository
            classSessionExamLevelRepository;

    @Override
    public List<ClassSessionStreamGroupResponse> getAllMappings() {

        return mappingRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public ClassSessionStreamGroupResponse createMapping(
            ClassSessionStreamGroupRequest request) {

        validateRequest(request);

        ClassSession classSession =
                findClassSession(request.classSessionId());

        Stream stream = findStream(request.streamId());

        AcademicGroup academicGroup =
                findAcademicGroup(request.academicGroupId());

        validateMapping(classSession, stream, academicGroup);

        var existingMapping =
                mappingRepository
                        .findByClassSession_IdAndStream_Id(
                                request.classSessionId(),
                                request.streamId()
                        );

        ClassSessionStreamGroup mapping;

        if (existingMapping.isPresent()) {

            mapping = existingMapping.get();

            if (Boolean.TRUE.equals(mapping.getActive())) {
                throw new BusinessException(
                        "A mapping already exists for this Class Session and Stream."
                );
            }

            // Reactivate and update the existing inactive mapping.
            mapping.setAcademicGroup(academicGroup);
            mapping.setActive(true);

        } else {

            mapping = new ClassSessionStreamGroup();

            mapping.setClassSession(classSession);
            mapping.setStream(stream);
            mapping.setAcademicGroup(academicGroup);
            mapping.setActive(true);
        }

        return mapToResponse(mappingRepository.save(mapping));
    }

    @Override
    @Transactional
    public ClassSessionStreamGroupResponse updateMapping(
            Long id,
            ClassSessionStreamGroupRequest request) {

        validateRequest(request);

        ClassSessionStreamGroup mapping = findMapping(id);

        ClassSession classSession =
                findClassSession(request.classSessionId());

        Stream stream = findStream(request.streamId());

        AcademicGroup academicGroup =
                findAcademicGroup(request.academicGroupId());

        validateMapping(classSession, stream, academicGroup);

        var existingMapping =
                mappingRepository
                        .findByClassSession_IdAndStream_Id(
                                request.classSessionId(),
                                request.streamId()
                        );

        if (existingMapping.isPresent()
                && !existingMapping.get().getId().equals(id)) {

            throw new BusinessException(
                    "Another mapping already exists for this Class Session and Stream."
            );
        }

        mapping.setClassSession(classSession);
        mapping.setStream(stream);
        mapping.setAcademicGroup(academicGroup);

        return mapToResponse(mappingRepository.save(mapping));
    }

    @Override
    @Transactional
    public ClassSessionStreamGroupResponse updateMappingStatus(
            Long id,
            boolean active) {

        ClassSessionStreamGroup mapping = findMapping(id);

        if (active) {
            validateMapping(
                    mapping.getClassSession(),
                    mapping.getStream(),
                    mapping.getAcademicGroup()
            );
        }

        mapping.setActive(active);

        return mapToResponse(mappingRepository.save(mapping));
    }

    private void validateMapping(
            ClassSession classSession,
            Stream stream,
            AcademicGroup academicGroup) {

        if (!Boolean.TRUE.equals(classSession.getActive())) {
            throw new BusinessException(
                    "Selected Class Session is inactive."
            );
        }

        if (!Boolean.TRUE.equals(stream.getActive())) {
            throw new BusinessException(
                    "Selected Stream is inactive."
            );
        }

        boolean streamAvailable =
                classSessionExamLevelRepository
                        .existsActiveStreamForClassSession(
                                classSession.getId(),
                                stream.getCode()
                        );

        if (!streamAvailable) {
            throw new BusinessException(
                    "Selected Stream is not available for this Class Session."
            );
        }

        if (!Boolean.TRUE.equals(academicGroup.getActive())) {
            throw new BusinessException(
                    "Selected Academic Group is inactive."
            );
        }

        if (!academicGroup.getClassSession().getId()
                .equals(classSession.getId())) {

            throw new BusinessException(
                    "Academic Group must belong to the selected Class Session."
            );
        }
    }

    private ClassSession findClassSession(Long id) {

        return classSessionRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Class Session : " + id
                        )
                );
    }

    private Stream findStream(Long id) {

        return streamRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Stream : " + id
                        )
                );
    }

    private AcademicGroup findAcademicGroup(Long id) {

        return academicGroupRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Academic Group : " + id
                        )
                );
    }

    private ClassSessionStreamGroup findMapping(Long id) {

        return mappingRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Class Session Stream Group Mapping : " + id
                        )
                );
    }

    private void validateRequest(
            ClassSessionStreamGroupRequest request) {

        if (request == null
                || request.classSessionId() == null
                || request.streamId() == null
                || request.academicGroupId() == null) {

            throw new BusinessException(
                    "Class Session, Stream and Academic Group are required."
            );
        }
    }

    private ClassSessionStreamGroupResponse mapToResponse(
            ClassSessionStreamGroup mapping) {

        return new ClassSessionStreamGroupResponse(
                mapping.getId(),
                mapping.getClassSession().getId(),
                mapping.getClassSession().getName(),
                mapping.getStream().getId(),
                mapping.getStream().getName(),
                mapping.getStream().getCode(),
                mapping.getAcademicGroup().getId(),
                mapping.getAcademicGroup().getName(),
                mapping.getActive()
        );
    }
}

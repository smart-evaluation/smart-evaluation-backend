
package com.smartexam.catalogue.service.impl;

import com.smartexam.catalogue.dto.request.ClassSessionRequest;
import com.smartexam.catalogue.dto.response.ClassSessionResponse;
import com.smartexam.catalogue.entity.ClassSession;
import com.smartexam.catalogue.repository.ClassSessionRepository;
import com.smartexam.catalogue.service.ClassSessionService;
import com.smartexam.common.exception.BusinessException;
import com.smartexam.common.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ClassSessionServiceImpl
        implements ClassSessionService {

    private final ClassSessionRepository repository;

    @Override
    @Transactional(readOnly = true)
    public List<ClassSessionResponse> getAll() {

        return repository
                .findAllByOrderByDisplayOrderAsc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassSessionResponse> getActive() {

        return repository
                .findByActiveTrueOrderByDisplayOrderAsc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClassSessionResponse getById(Long id) {

        ClassSession session = findSession(id);

        return mapToResponse(session);
    }

    @Override
    public ClassSessionResponse create(
            ClassSessionRequest request
    ) {

        validateRequest(request);

        String name = request.name().trim();

        if (repository.existsByNameIgnoreCase(name)) {
            throw new BusinessException(
                    "Class session name already exists: " + name
            );
        }

        validateNoOverlap(
                request.startClass(),
                request.endClass(),
                null
        );

        ClassSession session = new ClassSession();

        session.setName(name);
        session.setStartClass(request.startClass());
        session.setEndClass(request.endClass());
        session.setDisplayOrder(request.displayOrder());
        session.setActive(true);

        ClassSession saved = repository.save(session);

        return mapToResponse(saved);
    }

    @Override
    public ClassSessionResponse update(
            Long id,
            ClassSessionRequest request
    ) {

        validateRequest(request);

        ClassSession session = findSession(id);

        String name = request.name().trim();

        if (repository.existsByNameIgnoreCaseAndIdNot(
                name,
                id
        )) {
            throw new BusinessException(
                    "Class session name already exists: " + name
            );
        }

        validateNoOverlap(
                request.startClass(),
                request.endClass(),
                id
        );

        session.setName(name);
        session.setStartClass(request.startClass());
        session.setEndClass(request.endClass());
        session.setDisplayOrder(request.displayOrder());

        ClassSession updated = repository.save(session);

        return mapToResponse(updated);
    }

    @Override
    public ClassSessionResponse updateStatus(
            Long id,
            boolean active
    ) {

        ClassSession session = findSession(id);

        if (active) {
            validateNoOverlap(
                    session.getStartClass(),
                    session.getEndClass(),
                    id
            );
        }

        session.setActive(active);

        ClassSession updated = repository.save(session);

        return mapToResponse(updated);
    }

    private ClassSession findSession(Long id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Class Session : "+id
                        )
                );
    }

    private void validateRequest(ClassSessionRequest request) {

        if (request == null) {
            throw new BusinessException(
                    "Class session request is required"
            );
        }

        if (request.name() == null || request.name().isBlank()) {
            throw new BusinessException(
                    "Class session name is required"
            );
        }

        if (request.startClass() == null
                || request.endClass() == null) {
            throw new BusinessException(
                    "Start class and end class are required"
            );
        }

        if (request.startClass() < 1
                || request.startClass() > 12) {
            throw new BusinessException(
                    "Start class must be between 1 and 12"
            );
        }

        if (request.endClass() < 1
                || request.endClass() > 12) {
            throw new BusinessException(
                    "End class must be between 1 and 12"
            );
        }

        if (request.startClass() > request.endClass()) {
            throw new BusinessException(
                    "Start class cannot be greater than end class"
            );
        }

        if (request.displayOrder() == null
                || request.displayOrder() < 1) {
            throw new BusinessException(
                    "Display order must be greater than zero"
            );
        }
    }

    private void validateNoOverlap(
            Integer startClass,
            Integer endClass,
            Long excludedId
    ) {

        List<ClassSession> activeSessions =
                repository.findByActiveTrueOrderByDisplayOrderAsc();

        for (ClassSession existing : activeSessions) {

            if (excludedId != null
                    && existing.getId().equals(excludedId)) {
                continue;
            }

            boolean overlaps =
                    startClass <= existing.getEndClass()
                            && endClass >= existing.getStartClass();

            if (overlaps) {
                throw new BusinessException(
                        "Class range overlaps with existing session: "
                                + existing.getName()
                );
            }
        }
    }

    private ClassSessionResponse mapToResponse(
            ClassSession session
    ) {

        return new ClassSessionResponse(
                session.getId(),
                session.getName(),
                session.getStartClass(),
                session.getEndClass(),
                session.getDisplayOrder(),
                session.getActive()
        );
    }
}

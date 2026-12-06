
package com.smartexam.catalogue.service.impl;

import com.smartexam.catalogue.dto.request.CreateAcademicYearRequest;
import com.smartexam.catalogue.dto.response.AcademicYearResponse;
import com.smartexam.catalogue.entity.AcademicYear;
import com.smartexam.catalogue.repository.AcademicYearRepository;
import com.smartexam.catalogue.service.AcademicYearService;
import com.smartexam.common.exception.BusinessException;
import com.smartexam.common.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AcademicYearServiceImpl
        implements AcademicYearService {

    private final AcademicYearRepository repository;

    @Override
    @Transactional
    public AcademicYearResponse createAcademicYear(
            CreateAcademicYearRequest request) {

        validateRequest(request);

        String code = request.code()
                .trim()
                .toUpperCase(Locale.ROOT);

        String name = request.name().trim();

        if (repository.existsByCode(code)) {
            throw new BusinessException(
                    "Academic year code already exists: " + code
            );
        }

        validateNoDateOverlap(
                request.startDate(),
                request.endDate()
        );

        AcademicYear academicYear = new AcademicYear();

        academicYear.setCode(code);
        academicYear.setName(name);
        academicYear.setStartDate(request.startDate());
        academicYear.setEndDate(request.endDate());

        academicYear.setActive(
                request.active() == null
                        || request.active()
        );

        AcademicYear saved =
                repository.save(academicYear);

        return mapToResponse(saved);
    }

    @Override
    public List<AcademicYearResponse> getAllAcademicYears() {

        return repository.findAll()
                .stream()
                .sorted(
                        Comparator.comparing(
                                AcademicYear::getStartDate
                        ).reversed()
                )
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public List<AcademicYearResponse> getActiveAcademicYears() {

        return repository.findByActiveTrue()
                .stream()
                .sorted(
                        Comparator.comparing(
                                AcademicYear::getStartDate
                        ).reversed()
                )
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public AcademicYearResponse getAcademicYearById(
            Long id) {

        AcademicYear academicYear =
                repository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Academic Year not found: " + id
                                )
                        );

        return mapToResponse(academicYear);
    }

    private void validateRequest(
            CreateAcademicYearRequest request) {

        if (request == null) {
            throw new BusinessException(
                    "Academic year request is required"
            );
        }

        if (request.code() == null
                || request.code().isBlank()) {
            throw new BusinessException(
                    "Academic year code is required"
            );
        }

        if (request.name() == null
                || request.name().isBlank()) {
            throw new BusinessException(
                    "Academic year name is required"
            );
        }

        if (request.startDate() == null
                || request.endDate() == null) {
            throw new BusinessException(
                    "Academic year start and end dates are required"
            );
        }

        if (!request.endDate().isAfter(
                request.startDate())) {
            throw new BusinessException(
                    "Academic year end date must be after start date"
            );
        }
    }

    private void validateNoDateOverlap(
            java.time.LocalDate startDate,
            java.time.LocalDate endDate) {

        List<AcademicYear> existingYears =
                repository.findAll();

        for (AcademicYear existing : existingYears) {

            boolean overlaps =
                    !startDate.isAfter(existing.getEndDate())
                            && !endDate.isBefore(
                            existing.getStartDate()
                    );

            if (overlaps) {
                throw new BusinessException(
                        "Academic year dates overlap with existing year: "
                                + existing.getName()
                );
            }
        }
    }

    private AcademicYearResponse mapToResponse(
            AcademicYear academicYear) {

        return new AcademicYearResponse(
                academicYear.getId(),
                academicYear.getCode(),
                academicYear.getName(),
                academicYear.getStartDate(),
                academicYear.getEndDate(),
                academicYear.getActive()
        );
    }
}

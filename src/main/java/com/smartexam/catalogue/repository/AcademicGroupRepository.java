
package com.smartexam.catalogue.repository;

import com.smartexam.catalogue.dto.request.AcademicGroupSubjectsRequest;
import com.smartexam.catalogue.dto.response.AcademicGroupSubjectsResponse;
import com.smartexam.catalogue.entity.AcademicGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AcademicGroupRepository
        extends JpaRepository<AcademicGroup, Long> {

    List<AcademicGroup>
    findAllByOrderByClassSessionDisplayOrderAscDisplayOrderAsc();

    List<AcademicGroup>
    findByActiveTrueOrderByClassSessionDisplayOrderAscDisplayOrderAsc();

    List<AcademicGroup>
    findByClassSessionIdOrderByDisplayOrderAsc(Long classSessionId);

    List<AcademicGroup>
    findByClassSessionIdAndActiveTrueOrderByDisplayOrderAsc(
            Long classSessionId
    );

    Optional<AcademicGroup>
    findByIdAndActiveTrue(Long id);

    boolean existsByClassSessionIdAndNameIgnoreCase(
            Long classSessionId,
            String name
    );

    boolean existsByClassSessionIdAndNameIgnoreCaseAndIdNot(
            Long classSessionId,
            String name,
            Long id
    );

    boolean existsByClassSessionIdAndCodeIgnoreCase(
            Long classSessionId,
            String code
    );

    boolean existsByClassSessionIdAndCodeIgnoreCaseAndIdNot(
            Long classSessionId,
            String code,
            Long id
    );
}

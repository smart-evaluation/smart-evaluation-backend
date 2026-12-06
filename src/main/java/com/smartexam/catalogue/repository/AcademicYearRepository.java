
package com.smartexam.catalogue.repository;

import com.smartexam.catalogue.entity.AcademicYear;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AcademicYearRepository
        extends JpaRepository<AcademicYear, Long> {

    Optional<AcademicYear> findByCode(String code);

    boolean existsByCode(String code);

    List<AcademicYear> findByActiveTrue();

    Optional<AcademicYear> findByIdAndActiveTrue(Long id);
}

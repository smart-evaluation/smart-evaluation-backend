
package com.smartexam.catalogue.repository;

import com.smartexam.catalogue.entity.ExamLevel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamLevelRepository
        extends JpaRepository<ExamLevel, Long> {

    Optional<ExamLevel> findByExamVersion_IdAndCode(
            Long examVersionId,
            String code
    );

    boolean existsByExamVersion_IdAndCode(
            Long examVersionId,
            String code
    );

    List<ExamLevel> findByExamVersion_IdAndActiveTrueOrderByDisplayOrderAsc(
            Long examVersionId
    );

    List<ExamLevel> findByExamVersion_IdOrderByDisplayOrderAsc(
            Long examVersionId
    );

    boolean existsByExamVersion_IdAndCodeAndIdNot(
            Long examVersionId,
            String code,
            Long id
    );
}


package com.smartexam.catalogue.repository;

import com.smartexam.catalogue.entity.ExamVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamVersionRepository
        extends JpaRepository<ExamVersion, Long> {

    List<ExamVersion> findByExamIdOrderByExamYearDesc(
            Long examId
    );

    List<ExamVersion> findByExamIdAndActiveTrueOrderByExamYearDesc(
            Long examId
    );

    List<ExamVersion> findByActiveTrueOrderByExamYearDesc();

    Optional<ExamVersion> findByExamIdAndVersionCode(
            Long examId,
            String versionCode
    );

    boolean existsByExamIdAndVersionCode(
            Long examId,
            String versionCode
    );
}

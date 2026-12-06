
package com.smartexam.catalogue.repository;

import com.smartexam.catalogue.entity.Stream;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StreamRepository extends JpaRepository<Stream, Long> {

    List<Stream>
    findByExamLevelIdAndActiveTrueOrderByDisplayOrderAsc(
            Long examLevelId
    );

    List<Stream>
    findByExamLevelIdOrderByDisplayOrderAsc(
            Long examLevelId
    );

    Optional<Stream>
    findByExamLevelIdAndCode(
            Long examLevelId,
            String code
    );

    boolean existsByExamLevelIdAndCode(
            Long examLevelId,
            String code
    );

    boolean existsByCodeAndActiveTrue(String code);
}

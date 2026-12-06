
package com.smartexam.catalogue.repository;

import com.smartexam.catalogue.entity.ClassSessionExamLevel;
import com.smartexam.catalogue.entity.Stream;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ClassSessionExamLevelRepository
        extends JpaRepository<ClassSessionExamLevel, Long> {

    List<ClassSessionExamLevel> findByClassSession_Id(
            Long classSessionId
    );

    List<ClassSessionExamLevel>
    findByClassSession_IdAndExamLevel_ActiveTrue(
            Long classSessionId
    );

    @Query("""
            SELECT DISTINCT s
            FROM ClassSessionExamLevel mapping
            JOIN mapping.examLevel level
            JOIN level.streams s
            WHERE mapping.classSession.id = :classSessionId
              AND level.active = true
              AND s.active = true
            ORDER BY s.displayOrder ASC, s.name ASC
            """)
    List<Stream> findActiveStreamsByClassSessionId(
            @Param("classSessionId") Long classSessionId
    );

    @Query("""
    SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END
    FROM ClassSessionExamLevel mapping
    JOIN mapping.examLevel level
    JOIN level.streams s
    WHERE mapping.classSession.id = :classSessionId
      AND level.active = true
      AND s.active = true
      AND UPPER(s.code) = UPPER(:streamCode)
    """)
    boolean existsActiveStreamForClassSession(
            @Param("classSessionId") Long classSessionId,
            @Param("streamCode") String streamCode
    );
}

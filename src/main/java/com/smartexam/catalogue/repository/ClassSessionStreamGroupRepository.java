
package com.smartexam.catalogue.repository;

import com.smartexam.catalogue.entity.ClassSessionStreamGroup;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ClassSessionStreamGroupRepository
        extends JpaRepository<ClassSessionStreamGroup, Long> {

    Optional<ClassSessionStreamGroup>
    findByClassSession_IdAndStream_IdAndActiveTrue(
            Long classSessionId,
            Long streamId
    );
    Optional<ClassSessionStreamGroup>
    findByClassSession_IdAndStream_Id(
            Long classSessionId,
            Long streamId
    );
    @Query("""
    SELECT mapping
    FROM ClassSessionStreamGroup mapping
    JOIN mapping.stream stream
    JOIN mapping.academicGroup academicGroup
    WHERE mapping.classSession.id = :classSessionId
      AND UPPER(stream.code) = UPPER(:streamCode)
      AND mapping.active = true
      AND stream.active = true
      AND academicGroup.active = true
      AND academicGroup.classSession.id = :classSessionId
    """)
    Optional<ClassSessionStreamGroup> findActiveMapping(
            @Param("classSessionId") Long classSessionId,
            @Param("streamCode") String streamCode
    );
}

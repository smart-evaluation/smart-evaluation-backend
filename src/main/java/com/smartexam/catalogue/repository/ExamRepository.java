package com.smartexam.catalogue.repository;

import com.smartexam.catalogue.entity.Exam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExamRepository
        extends JpaRepository<Exam, Long> {

    Optional<Exam> findByCode(String code);

    boolean existsByCode(String code);

    List<Exam> findByCategoryIdAndActiveTrueOrderByDisplayOrderAsc(
            Long categoryId
    );

    List<Exam> findByCategoryIdOrderByDisplayOrderAsc(
            Long categoryId
    );

    List<Exam> findByActiveTrueOrderByDisplayOrderAsc();

    boolean existsByCategoryIdAndCode(
            Long categoryId,
            String code
    );

    long countByActiveTrue();

    @Query(
            value = """
        SELECT e
        FROM Exam e
        WHERE
            (:search IS NULL OR
                LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%')) OR
                LOWER(e.code) LIKE LOWER(CONCAT('%', :search, '%')))
            AND (:categoryId IS NULL OR e.category.id = :categoryId)
            AND (:active IS NULL OR e.active = :active)
        ORDER BY e.displayOrder ASC, e.createdAt DESC
        """,
            countQuery = """
        SELECT COUNT(e)
        FROM Exam e
        WHERE
            (:search IS NULL OR
                LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%')) OR
                LOWER(e.code) LIKE LOWER(CONCAT('%', :search, '%')))
            AND (:categoryId IS NULL OR e.category.id = :categoryId)
            AND (:active IS NULL OR e.active = :active)
        """
    )
    Page<Exam> searchAdminExams(
            @Param("search") String search,
            @Param("categoryId") Long categoryId,
            @Param("active") Boolean active,
            Pageable pageable
    );

    boolean existsByCodeAndIdNot(String code, Long id);
}
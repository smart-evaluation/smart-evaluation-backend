
package com.smartexam.user.repository;

import com.smartexam.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByMobile(String mobile);

    boolean existsByEmail(String email);

    boolean existsByMobile(String mobile);

    boolean existsByMobileAndIdNot(String mobile, Long id);

    long countByRoles_Name(String name);

    @Query(
            value = """
        SELECT u
        FROM User u
        JOIN u.roles r
        WHERE r.name = :roleName
        """,
            countQuery = """
        SELECT COUNT(DISTINCT u.id)
        FROM User u
        JOIN u.roles r
        WHERE r.name = :roleName
        """
    )
    Page<User> findStudentsByRole(
            @Param("roleName") String roleName,
            Pageable pageable
    );
    @Query(
            value = """
        SELECT u
        FROM User u
        JOIN u.roles r
        WHERE r.name = :roleName
          AND (:search IS NULL OR
               LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR
               LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) OR
               LOWER(u.mobile) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:enabled IS NULL OR u.enabled = :enabled)
        """,
            countQuery = """
        SELECT COUNT(DISTINCT u.id)
        FROM User u
        JOIN u.roles r
        WHERE r.name = :roleName
          AND (:search IS NULL OR
               LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR
               LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) OR
               LOWER(u.mobile) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:enabled IS NULL OR u.enabled = :enabled)
        """
    )
    Page<User> searchStudents(
            @Param("roleName") String roleName,
            @Param("search") String search,
            @Param("enabled") Boolean enabled,
            Pageable pageable
    );
}


package com.smartexam.catalogue.repository;

import com.smartexam.catalogue.entity.ClassSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClassSessionRepository
        extends JpaRepository<ClassSession, Long> {

    List<ClassSession>
    findByActiveTrueOrderByDisplayOrderAsc();

    List<ClassSession>
    findAllByOrderByDisplayOrderAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(
            String name,
            Long id
    );
}

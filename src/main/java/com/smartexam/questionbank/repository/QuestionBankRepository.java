package com.smartexam.questionbank.repository;

import com.smartexam.questionbank.entity.QuestionBank;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuestionBankRepository
        extends JpaRepository<QuestionBank, Long> {

    boolean existsByCode(String code);

    Optional<QuestionBank> findByCode(String code);
}
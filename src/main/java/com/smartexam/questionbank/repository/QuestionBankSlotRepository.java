package com.smartexam.questionbank.repository;

import com.smartexam.questionbank.entity.QuestionBankSlot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuestionBankSlotRepository
        extends JpaRepository<QuestionBankSlot, Long> {

    List<QuestionBankSlot> findByQuestionBankIdOrderBySlotNumberAsc(
            Long questionBankId
    );

    Optional<QuestionBankSlot> findByQuestionBankIdAndSlotNumber(
            Long questionBankId,
            Integer slotNumber
    );

    boolean existsByQuestionBankIdAndSlotNumber(
            Long questionBankId,
            Integer slotNumber
    );
}
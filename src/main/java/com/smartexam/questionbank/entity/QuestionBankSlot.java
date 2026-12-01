
package com.smartexam.questionbank.entity;

import com.smartexam.exampaper.entity.ExamPaper;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "question_bank_slots",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_bank_slot_number",
                        columnNames = {"question_bank_id", "slot_number"}
                ),
                @UniqueConstraint(
                        name = "uk_bank_slot_exam_paper",
                        columnNames = "exam_paper_id"
                )
        },
        indexes = {
                @Index(name = "idx_bank_slot_bank", columnList = "question_bank_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionBankSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_bank_id", nullable = false)
    private QuestionBank questionBank;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_paper_id", nullable = false)
    private ExamPaper examPaper;

    @Column(name = "slot_number", nullable = false)
    private Integer slotNumber;

    @Column(name = "slot_name", nullable = false, length = 150)
    private String slotName;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}

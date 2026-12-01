
package com.smartexam.questionbank.entity;

import com.smartexam.examattempt.entity.ExamAttempt;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "student_slot_attempts",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_enrollment_slot",
                        columnNames = {"enrollment_id", "question_bank_slot_id"}
                ),
                @UniqueConstraint(
                        name = "uk_student_slot_exam_attempt",
                        columnNames = "exam_attempt_id"
                )
        },
        indexes = {
                @Index(
                        name = "idx_slot_attempt_enrollment",
                        columnList = "enrollment_id"
                ),
                @Index(
                        name = "idx_slot_attempt_slot",
                        columnList = "question_bank_slot_id"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentSlotAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false)
    private StudentExamEnrollment enrollment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_bank_slot_id", nullable = false)
    private QuestionBankSlot questionBankSlot;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_attempt_id", nullable = false)
    private ExamAttempt examAttempt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}

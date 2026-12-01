
package com.smartexam.questionbank.entity;

import com.smartexam.catalogue.entity.Exam;
import com.smartexam.catalogue.entity.ExamLevel;
import com.smartexam.catalogue.entity.Subject;
import com.smartexam.user.entity.User;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "question_banks",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_question_bank_code",
                        columnNames = "code"
                )
        },
        indexes = {
                @Index(name = "idx_question_bank_exam", columnList = "exam_id"),
                @Index(name = "idx_question_bank_subject", columnList = "subject_id"),
                @Index(name = "idx_question_bank_status", columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionBank {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_level_id", nullable = false)
    private ExamLevel examLevel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, unique = true, length = 75)
    private String code;

    @Column(name = "total_questions", nullable = false)
    @Builder.Default
    private Integer totalQuestions = 200;

    @Column(name = "questions_per_slot", nullable = false)
    @Builder.Default
    private Integer questionsPerSlot = 50;

    @Column(name = "total_slots", nullable = false)
    @Builder.Default
    private Integer totalSlots = 4;

    @Column(name = "distribution_type", nullable = false, length = 20)
    @Builder.Default
    private String distributionType = "RANDOM";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "DRAFT";

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;

        if (totalQuestions == null) totalQuestions = 200;
        if (questionsPerSlot == null) questionsPerSlot = 50;
        if (totalSlots == null) totalSlots = 4;
        if (distributionType == null) distributionType = "RANDOM";
        if (status == null) status = "DRAFT";
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

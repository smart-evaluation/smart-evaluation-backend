
package com.smartexam.questionbank.entity;

import com.smartexam.user.entity.User;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "student_exam_enrollments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_student_question_bank",
                        columnNames = {"student_id", "question_bank_id"}
                )
        },
        indexes = {
                @Index(name = "idx_enrollment_student", columnList = "student_id"),
                @Index(name = "idx_enrollment_bank", columnList = "question_bank_id"),
                @Index(name = "idx_enrollment_status", columnList = "enrollment_status")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentExamEnrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_bank_id", nullable = false)
    private QuestionBank questionBank;

    @Column(name = "enrollment_status", nullable = false, length = 20)
    @Builder.Default
    private String enrollmentStatus = "ACTIVE";

    @Column(name = "enrolled_at", nullable = false)
    private LocalDateTime enrolledAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();

        enrolledAt = enrolledAt == null ? now : enrolledAt;
        createdAt = now;
        updatedAt = now;

        if (enrollmentStatus == null) {
            enrollmentStatus = "ACTIVE";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}

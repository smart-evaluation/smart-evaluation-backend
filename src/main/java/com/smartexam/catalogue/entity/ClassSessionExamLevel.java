
package com.smartexam.catalogue.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "class_session_exam_levels",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_class_session_exam_level",
                        columnNames = {
                                "class_session_id",
                                "exam_level_id"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_csel_exam_level",
                        columnList = "exam_level_id"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class ClassSessionExamLevel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "class_session_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_csel_class_session"
            )
    )
    private ClassSession classSession;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "exam_level_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_csel_exam_level"
            )
    )
    private ExamLevel examLevel;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}

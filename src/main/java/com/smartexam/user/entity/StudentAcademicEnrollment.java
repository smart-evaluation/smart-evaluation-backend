
package com.smartexam.user.entity;

import com.smartexam.catalogue.entity.AcademicGroup;

import com.smartexam.catalogue.entity.ClassSession;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "student_academic_enrollments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_student_academic_enrollment",
                        columnNames = {"student_id"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_academic_enrollment_student",
                        columnList = "student_id"
                ),
                @Index(
                        name = "idx_academic_enrollment_group",
                        columnList = "academic_group_id"
                ),
                @Index(
                        name = "idx_academic_enrollment_status",
                        columnList = "enrollment_status"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentAcademicEnrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "academic_group_id", nullable = true)
    private AcademicGroup academicGroup;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "class_session_id", nullable = true)
    private ClassSession classSession;

    @Column(name = "enrollment_status", nullable = false, length = 20)
    @Builder.Default
    private String enrollmentStatus = "ACTIVE";

    @Column(name = "enrolled_at", nullable = false)
    private LocalDateTime enrolledAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "stream_code", length = 50)
    private String streamCode;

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

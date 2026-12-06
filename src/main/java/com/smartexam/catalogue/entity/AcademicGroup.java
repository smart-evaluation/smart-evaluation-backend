package com.smartexam.catalogue.entity;

import com.smartexam.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
        name = "academic_groups",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_academic_group_session_name",
                        columnNames = {"class_session_id", "name"}
                ),
                @UniqueConstraint(
                        name = "uk_academic_group_session_code",
                        columnNames = {"class_session_id", "code"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AcademicGroup extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "class_session_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_academic_group_class_session"
            )
    )
    private ClassSession classSession;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 100)
    private String code;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "academic_group_subjects",
            joinColumns = @JoinColumn(name = "academic_group_id"),
            inverseJoinColumns = @JoinColumn(name = "subject_id")
    )
    private Set<Subject> subjects = new HashSet<>();
}
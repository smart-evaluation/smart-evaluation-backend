
package com.smartexam.catalogue.entity;

import com.smartexam.common.BaseEntity;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "class_session_stream_groups",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_class_session_stream",
                        columnNames = {
                                "class_session_id",
                                "stream_id"
                        }
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class ClassSessionStreamGroup extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "class_session_id",
            nullable = false
    )
    private ClassSession classSession;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "stream_id",
            nullable = false
    )
    private Stream stream;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "academic_group_id",
            nullable = false
    )
    private AcademicGroup academicGroup;

    @Column(nullable = false)
    private Boolean active = true;
}

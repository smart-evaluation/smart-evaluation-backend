
package com.smartexam.catalogue.entity;

import com.smartexam.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "class_sessions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_class_sessions_name",
                        columnNames = "name"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class    ClassSession extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "start_class", nullable = false)
    private Integer startClass;

    @Column(name = "end_class", nullable = false)
    private Integer endClass;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder;

    @Column(nullable = false)
    private Boolean active = true;
}

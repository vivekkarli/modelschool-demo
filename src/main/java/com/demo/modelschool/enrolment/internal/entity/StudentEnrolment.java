package com.demo.modelschool.enrolment.internal.entity;

import com.demo.modelschool.common.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "student_enrolment")
@Getter
@Setter
@NoArgsConstructor
public class StudentEnrolment extends AuditableEntity {

    @EmbeddedId
    private StudentEnrolmentId id;

    @Column(name = "standard_id", nullable = false)
    private Integer standardId;

    @Column(name = "section", length = 10, nullable = false)
    private String section;
}

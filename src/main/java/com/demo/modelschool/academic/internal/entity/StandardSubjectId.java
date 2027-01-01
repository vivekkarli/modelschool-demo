package com.demo.modelschool.academic.internal.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class StandardSubjectId implements Serializable {

    @Column(name = "standard_id")
    private Integer standardId;

    @Column(name = "subject_id")
    private Integer subjectId;
}

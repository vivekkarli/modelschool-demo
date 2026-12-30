package com.demo.modelschool.enrolment.internal.entity;

import com.demo.modelschool.enrolment.internal.entity.*;
import com.demo.modelschool.enrolment.internal.repository.*;
import com.demo.modelschool.enrolment.internal.dto.*;
import com.demo.modelschool.enrolment.internal.service.*;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "student_scholarship")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StudentScholarship {

    @EmbeddedId
    private StudentScholarshipId id;

    @Column(name = "academic_year", length = 7, nullable = false)
    private String academicYear;
}

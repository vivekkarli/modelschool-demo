package com.demo.modelschool.enrolment.internal.entity;

import com.demo.modelschool.enrolment.internal.entity.*;
import com.demo.modelschool.enrolment.internal.repository.*;
import com.demo.modelschool.enrolment.internal.dto.*;
import com.demo.modelschool.enrolment.internal.service.*;

import com.demo.modelschool.common.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "student_fee")
@Getter
@Setter
@NoArgsConstructor
public class StudentFee extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "student_id", nullable = false)
    private Integer studentId;

    @Column(name = "academic_year", length = 7, nullable = false)
    private String academicYear;

    @Column(name = "total_fees", precision = 12, scale = 2, nullable = false)
    private BigDecimal totalFees;

    @Column(name = "next_instalment_on")
    private LocalDate nextInstalmentOn;

    @Column(name = "remarks", length = 500)
    private String remarks;
}

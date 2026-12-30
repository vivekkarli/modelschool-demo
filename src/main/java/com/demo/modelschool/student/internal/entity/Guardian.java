package com.demo.modelschool.student.internal.entity;

import com.demo.modelschool.student.internal.entity.*;
import com.demo.modelschool.student.internal.repository.*;
import com.demo.modelschool.student.internal.dto.*;
import com.demo.modelschool.student.internal.service.*;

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

@Entity
@Table(name = "guardian")
@Getter
@Setter
@NoArgsConstructor
public class Guardian extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "name", length = 150, nullable = false)
    private String name;

    @Column(name = "contact_number", length = 20, nullable = false)
    private String contactNumber;

    @Column(name = "address_line_1", length = 255, nullable = false)
    private String addressLine1;

    @Column(name = "address_line_2", length = 255)
    private String addressLine2;

    @Column(name = "address_line_3", length = 255)
    private String addressLine3;

    @Column(name = "district", length = 100, nullable = false)
    private String district;

    @Column(name = "state", length = 100, nullable = false)
    private String state;

    @Column(name = "pin_code", length = 10, nullable = false)
    private String pinCode;
}

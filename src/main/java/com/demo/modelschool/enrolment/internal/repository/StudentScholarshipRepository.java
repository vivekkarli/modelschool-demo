package com.demo.modelschool.enrolment.internal.repository;

import com.demo.modelschool.enrolment.internal.entity.*;
import com.demo.modelschool.enrolment.internal.repository.*;
import com.demo.modelschool.enrolment.internal.dto.*;
import com.demo.modelschool.enrolment.internal.service.*;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentScholarshipRepository extends JpaRepository<StudentScholarship, StudentScholarshipId> {

    List<StudentScholarship> findByIdStudentId(Integer studentId);

    List<StudentScholarship> findByIdStudentIdAndAcademicYear(Integer studentId, String academicYear);
}

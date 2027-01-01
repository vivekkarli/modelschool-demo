package com.demo.modelschool.enrolment.internal.repository;

import com.demo.modelschool.enrolment.internal.entity.*;
import com.demo.modelschool.enrolment.internal.repository.*;
import com.demo.modelschool.enrolment.internal.dto.*;
import com.demo.modelschool.enrolment.internal.service.*;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentActivityRepository extends JpaRepository<StudentActivity, StudentActivityId> {

    List<StudentActivity> findByIdStudentId(Integer studentId);

    List<StudentActivity> findByIdStudentIdAndAcademicYear(Integer studentId, String academicYear);
}

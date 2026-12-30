package com.demo.modelschool.enrolment.internal.repository;

import com.demo.modelschool.enrolment.internal.entity.*;
import com.demo.modelschool.enrolment.internal.repository.*;
import com.demo.modelschool.enrolment.internal.dto.*;
import com.demo.modelschool.enrolment.internal.service.*;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StudentFeeRepository extends JpaRepository<StudentFee, Integer> {

    List<StudentFee> findByStudentId(Integer studentId);

    Optional<StudentFee> findByStudentIdAndAcademicYear(Integer studentId, String academicYear);

    List<StudentFee> findByStudentIdIn(Collection<Integer> studentIds);
}

package com.demo.modelschool.enrolment.internal.repository;

import com.demo.modelschool.enrolment.internal.entity.*;
import com.demo.modelschool.enrolment.internal.repository.*;
import com.demo.modelschool.enrolment.internal.dto.*;
import com.demo.modelschool.enrolment.internal.service.*;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface StudentFeeInstalmentRepository extends JpaRepository<StudentFeeInstalment, Integer> {

    List<StudentFeeInstalment> findByStudentFeeIdOrderByInstalmentNoAsc(Integer studentFeeId);

    List<StudentFeeInstalment> findByStudentFeeIdInOrderByInstalmentNoAsc(Collection<Integer> studentFeeIds);
}

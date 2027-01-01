package com.demo.modelschool.academic.internal.repository;

import com.demo.modelschool.academic.internal.entity.*;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StandardFeeStructureRepository extends JpaRepository<StandardFeeStructure, Integer> {

    Optional<StandardFeeStructure> findByStandardIdAndAcademicYearName(Integer standardId, String academicYear);
}

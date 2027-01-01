package com.demo.modelschool.academic.internal.repository;

import com.demo.modelschool.academic.internal.entity.TeacherSubjectAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TeacherSubjectAllocationRepository extends JpaRepository<TeacherSubjectAllocation, Integer> {

    boolean existsByStudentClassIdAndSubjectId(Integer studentClassId, Integer subjectId);

    Optional<TeacherSubjectAllocation> findByIdAndTeacherId(Integer id, Integer teacherId);

    @Query("""
            SELECT a FROM TeacherSubjectAllocation a
            JOIN FETCH a.studentClass sc
            JOIN FETCH sc.standard
            JOIN FETCH a.subject s
            WHERE a.teacher.id = :teacherId
              AND (:academicYear IS NULL OR sc.academicYear.name = :academicYear)
            ORDER BY sc.academicYear.name DESC, sc.standard.id ASC, sc.section ASC, s.name ASC
            """)
    List<TeacherSubjectAllocation> findByTeacherId(
            @Param("teacherId") Integer teacherId,
            @Param("academicYear") String academicYear
    );

    @Query("""
            SELECT a FROM TeacherSubjectAllocation a
            JOIN FETCH a.teacher t
            JOIN FETCH a.subject s
            WHERE a.studentClass.id = :classId
            ORDER BY s.name ASC
            """)
    List<TeacherSubjectAllocation> findByStudentClassId(@Param("classId") Integer classId);
}

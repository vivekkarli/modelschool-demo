package com.demo.modelschool.academic.internal.repository;

import com.demo.modelschool.academic.internal.entity.*;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StudentClassRepository extends JpaRepository<StudentClass, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT sc FROM StudentClass sc
            JOIN FETCH sc.standard
            WHERE sc.academicYear.name = :academicYear
              AND sc.standard.id = :standardId
              AND sc.section = :section
            """)
    Optional<StudentClass> findForUpdate(
            @Param("academicYear") String academicYear,
            @Param("standardId") Integer standardId,
            @Param("section") String section
    );

    @Query("""
            SELECT sc FROM StudentClass sc
            JOIN FETCH sc.standard
            WHERE sc.academicYear.name = :academicYear
              AND sc.standard.id = :standardId
              AND sc.section = :section
            """)
    Optional<StudentClass> findWithStandard(
            @Param("academicYear") String academicYear,
            @Param("standardId") Integer standardId,
            @Param("section") String section
    );

    @Query("""
            SELECT sc FROM StudentClass sc
            JOIN FETCH sc.standard
            WHERE sc.academicYear.name IN :academicYears
            """)
    List<StudentClass> findWithStandardByAcademicYears(@Param("academicYears") Collection<String> academicYears);

    @Query("""
            SELECT sc FROM StudentClass sc
            JOIN FETCH sc.standard
            LEFT JOIN FETCH sc.classTeacher
            WHERE sc.id = :classId
            """)
    Optional<StudentClass> findDetailedById(@Param("classId") Integer classId);

    @Query("""
            SELECT sc FROM StudentClass sc
            JOIN FETCH sc.standard
            WHERE sc.classTeacher.id = :teacherId
              AND (:academicYear IS NULL OR sc.academicYear.name = :academicYear)
            ORDER BY sc.academicYear.name DESC, sc.standard.id ASC, sc.section ASC
            """)
    List<StudentClass> findByClassTeacherId(
            @Param("teacherId") Integer teacherId,
            @Param("academicYear") String academicYear
    );
}

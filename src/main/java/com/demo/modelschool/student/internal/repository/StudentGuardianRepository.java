package com.demo.modelschool.student.internal.repository;

import com.demo.modelschool.student.internal.entity.StudentGuardian;
import com.demo.modelschool.student.internal.entity.StudentGuardianId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface StudentGuardianRepository extends JpaRepository<StudentGuardian, StudentGuardianId> {

    @Query("""
            SELECT sg FROM StudentGuardian sg
            JOIN FETCH sg.guardian
            WHERE sg.id.studentId = :studentId
            ORDER BY sg.id.guardianId ASC
            """)
    List<StudentGuardian> findByStudentIdWithDetails(@Param("studentId") Integer studentId);

    @Query("""
            SELECT DISTINCT sg.id.studentId FROM StudentGuardian sg
            WHERE sg.id.studentId IN :studentIds
            """)
    Set<Integer> findStudentIdsWithGuardian(@Param("studentIds") Collection<Integer> studentIds);
}

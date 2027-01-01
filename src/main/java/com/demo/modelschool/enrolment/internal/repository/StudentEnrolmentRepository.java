package com.demo.modelschool.enrolment.internal.repository;

import com.demo.modelschool.enrolment.internal.entity.StudentEnrolment;
import com.demo.modelschool.enrolment.internal.entity.StudentEnrolmentId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StudentEnrolmentRepository extends JpaRepository<StudentEnrolment, StudentEnrolmentId> {

    long countByIdAcademicYearAndStandardIdAndSection(String academicYear, Integer standardId, String section);

    List<StudentEnrolment> findByIdAcademicYearAndStandardIdAndSectionOrderByIdStudentIdAsc(
            String academicYear,
            Integer standardId,
            String section
    );

    List<StudentEnrolment> findByIdStudentIdOrderByIdAcademicYearDesc(Integer studentId);

    Optional<StudentEnrolment> findByIdStudentIdAndIdAcademicYear(Integer studentId, String academicYear);

    List<StudentEnrolment> findByIdStudentIdIn(Collection<Integer> studentIds);

    @Query("""
            SELECT e FROM StudentEnrolment e
            WHERE (:academicYear IS NULL OR e.id.academicYear = :academicYear)
              AND (:standardId IS NULL OR e.standardId = :standardId)
              AND (:section IS NULL OR e.section = :section)
              AND (:incompleteOnly = false
                   OR NOT EXISTS (
                       SELECT 1 FROM StudentGuardian sg WHERE sg.id.studentId = e.id.studentId
                   )
                   OR NOT EXISTS (
                       SELECT 1 FROM StudentFee sf
                       WHERE sf.studentId = e.id.studentId AND sf.academicYear = e.id.academicYear
                   ))
            """)
    Page<StudentEnrolment> search(
            @Param("academicYear") String academicYear,
            @Param("standardId") Integer standardId,
            @Param("section") String section,
            @Param("incompleteOnly") boolean incompleteOnly,
            Pageable pageable
    );
}

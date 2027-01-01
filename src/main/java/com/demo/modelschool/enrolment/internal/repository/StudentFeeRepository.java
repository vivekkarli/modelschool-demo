package com.demo.modelschool.enrolment.internal.repository;

import com.demo.modelschool.enrolment.internal.entity.StudentFee;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StudentFeeRepository extends JpaRepository<StudentFee, Integer> {

    List<StudentFee> findByStudentId(Integer studentId);

    Optional<StudentFee> findByStudentIdAndAcademicYear(Integer studentId, String academicYear);

    List<StudentFee> findByStudentIdIn(Collection<Integer> studentIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT sf FROM StudentFee sf WHERE sf.studentId = :studentId AND sf.academicYear = :academicYear")
    Optional<StudentFee> findForUpdate(
            @Param("studentId") Integer studentId,
            @Param("academicYear") String academicYear
    );

    @Query(value = """
            SELECT sf FROM StudentFee sf
            WHERE (:academicYear IS NULL OR sf.academicYear = :academicYear)
              AND sf.totalFees > COALESCE((
                  SELECT SUM(i.amountPaid) FROM StudentFeeInstalment i WHERE i.studentFee.id = sf.id
              ), 0)
              AND (:overdueOnly = false OR (sf.nextInstalmentOn IS NOT NULL AND sf.nextInstalmentOn < :today))
            """,
            countQuery = """
            SELECT COUNT(sf) FROM StudentFee sf
            WHERE (:academicYear IS NULL OR sf.academicYear = :academicYear)
              AND sf.totalFees > COALESCE((
                  SELECT SUM(i.amountPaid) FROM StudentFeeInstalment i WHERE i.studentFee.id = sf.id
              ), 0)
              AND (:overdueOnly = false OR (sf.nextInstalmentOn IS NOT NULL AND sf.nextInstalmentOn < :today))
            """)
    Page<StudentFee> findPendingFees(
            @Param("academicYear") String academicYear,
            @Param("overdueOnly") boolean overdueOnly,
            @Param("today") LocalDate today,
            Pageable pageable
    );
}

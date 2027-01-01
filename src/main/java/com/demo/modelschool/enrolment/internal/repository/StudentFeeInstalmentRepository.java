package com.demo.modelschool.enrolment.internal.repository;

import com.demo.modelschool.enrolment.internal.entity.StudentFeeInstalment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface StudentFeeInstalmentRepository extends JpaRepository<StudentFeeInstalment, Integer> {

    List<StudentFeeInstalment> findByStudentFeeIdOrderByInstalmentNoAsc(Integer studentFeeId);

    List<StudentFeeInstalment> findByStudentFeeIdInOrderByInstalmentNoAsc(Collection<Integer> studentFeeIds);

    @Query("SELECT COALESCE(MAX(i.instalmentNo), 0) FROM StudentFeeInstalment i WHERE i.studentFee.id = :feeId")
    int findMaxInstalmentNo(@Param("feeId") Integer feeId);
}

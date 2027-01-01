package com.demo.modelschool.student.internal.repository;

import com.demo.modelschool.student.internal.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Integer> {

    Optional<Student> findByEmail(String email);

    Optional<Student> findByPhoneNumber(String phoneNumber);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Student s SET s.userId = :userId WHERE s.id = :profileId AND s.userId IS NULL")
    int linkUserAccount(@Param("profileId") Integer profileId, @Param("userId") Integer userId);
}

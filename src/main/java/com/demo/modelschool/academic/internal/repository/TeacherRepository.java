package com.demo.modelschool.academic.internal.repository;

import com.demo.modelschool.academic.internal.entity.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TeacherRepository extends JpaRepository<Teacher, Integer> {

    Optional<Teacher> findByEmail(String email);

    Optional<Teacher> findByPhoneNumber(String phoneNumber);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Teacher t SET t.userId = :userId WHERE t.id = :profileId AND t.userId IS NULL")
    int linkUserAccount(@Param("profileId") Integer profileId, @Param("userId") Integer userId);
}

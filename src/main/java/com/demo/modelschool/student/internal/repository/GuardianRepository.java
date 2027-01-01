package com.demo.modelschool.student.internal.repository;

import com.demo.modelschool.student.internal.entity.Guardian;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface GuardianRepository extends JpaRepository<Guardian, Integer> {

    Optional<Guardian> findByEmail(String email);

    Optional<Guardian> findByPhoneNumber(String phoneNumber);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Guardian g SET g.userId = :userId WHERE g.id = :profileId AND g.userId IS NULL")
    int linkUserAccount(@Param("profileId") Integer profileId, @Param("userId") Integer userId);
}

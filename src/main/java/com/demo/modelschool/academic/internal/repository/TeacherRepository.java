package com.demo.modelschool.academic.internal.repository;

import com.demo.modelschool.academic.internal.entity.Teacher;
import com.demo.modelschool.academic.internal.entity.TeacherStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TeacherRepository extends JpaRepository<Teacher, Integer> {

    Optional<Teacher> findByEmail(String email);

    Optional<Teacher> findByPhoneNumber(String phoneNumber);

    Optional<Teacher> findByEmployeeId(String employeeId);

    Optional<Teacher> findByUserId(Integer userId);

    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByEmployeeId(String employeeId);

    @Query("""
            SELECT t FROM Teacher t
            WHERE (:status IS NOT NULL AND t.status = :status
                   OR :status IS NULL AND (:includeInactive = true OR t.status <> com.demo.modelschool.academic.internal.entity.TeacherStatus.INACTIVE))
              AND (:accountLinked IS NULL
                   OR (:accountLinked = true AND t.userId IS NOT NULL)
                   OR (:accountLinked = false AND t.userId IS NULL))
              AND (:query IS NULL
                   OR LOWER(t.firstName) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(COALESCE(t.middleName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(COALESCE(t.lastName, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(COALESCE(t.email, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(COALESCE(t.phoneNumber, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(COALESCE(t.employeeId, '')) LIKE LOWER(CONCAT('%', :query, '%')))
            """)
    Page<Teacher> search(
            @Param("query") String query,
            @Param("status") TeacherStatus status,
            @Param("includeInactive") boolean includeInactive,
            @Param("accountLinked") Boolean accountLinked,
            Pageable pageable
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Teacher t SET t.userId = :userId WHERE t.id = :profileId AND t.userId IS NULL")
    int linkUserAccount(@Param("profileId") Integer profileId, @Param("userId") Integer userId);
}

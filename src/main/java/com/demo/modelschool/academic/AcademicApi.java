package com.demo.modelschool.academic;

import com.demo.modelschool.common.AccountContactInfo;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface AcademicApi {

    void requireAcademicYearExists(String academicYear);

    String requireRelationshipExists(String rawRelationshipName);

    ClassInfo lockAndGetClass(String academicYear, Integer standardId, String section);

    Optional<ClassInfo> findClass(String academicYear, Integer standardId, String section);

    ClassInfo getClassById(Integer classId);

    List<ClassInfo> findClassesByAcademicYears(Collection<String> academicYears);

    Optional<BigDecimal> findStandardFee(Integer standardId, String academicYear);

    FeeItemInfo getActivityForAcademicYear(Integer activityId, String academicYear);

    Map<Integer, FeeItemInfo> findActivitiesByIds(Collection<Integer> activityIds);

    FeeItemInfo getScholarshipForAcademicYear(Integer scholarshipId, String academicYear);

    Map<Integer, FeeItemInfo> findScholarshipsByIds(Collection<Integer> scholarshipIds);

    AccountContactInfo verifyTeacherForSignup(String email, String phoneNumber);

    void linkTeacherAccount(Integer teacherId, Integer userId);
}

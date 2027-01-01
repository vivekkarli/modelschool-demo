package com.demo.modelschool.academic.internal.service;

import com.demo.modelschool.academic.AcademicApi;
import com.demo.modelschool.academic.ClassInfo;
import com.demo.modelschool.academic.FeeItemInfo;
import com.demo.modelschool.academic.internal.entity.Activity;
import com.demo.modelschool.academic.internal.entity.Relationship;
import com.demo.modelschool.academic.internal.entity.Scholarship;
import com.demo.modelschool.academic.internal.entity.StandardFeeStructure;
import com.demo.modelschool.academic.internal.entity.StudentClass;
import com.demo.modelschool.academic.internal.entity.Teacher;
import com.demo.modelschool.academic.internal.repository.AcademicYearRepository;
import com.demo.modelschool.academic.internal.repository.ActivityRepository;
import com.demo.modelschool.academic.internal.repository.RelationshipRepository;
import com.demo.modelschool.academic.internal.repository.ScholarshipRepository;
import com.demo.modelschool.academic.internal.repository.StandardFeeStructureRepository;
import com.demo.modelschool.academic.internal.repository.StudentClassRepository;
import com.demo.modelschool.academic.internal.repository.TeacherRepository;
import com.demo.modelschool.common.AccountContactInfo;
import com.demo.modelschool.common.ApiException;
import com.demo.modelschool.common.ContactMatchSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
class AcademicApiImpl implements AcademicApi {

    private final AcademicYearRepository academicYearRepository;
    private final RelationshipRepository relationshipRepository;
    private final StudentClassRepository studentClassRepository;
    private final StandardFeeStructureRepository feeStructureRepository;
    private final ActivityRepository activityRepository;
    private final ScholarshipRepository scholarshipRepository;
    private final TeacherRepository teacherRepository;

    @Override
    @Transactional(readOnly = true)
    public void requireAcademicYearExists(String academicYear) {
        if (!academicYearRepository.existsById(academicYear)) {
            throw ApiException.notFound("ACADEMIC_YEAR_NOT_FOUND",
                    "Academic year '" + academicYear + "' does not exist.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public String requireRelationshipExists(String rawRelationshipName) {
        String normalized = rawRelationshipName.trim().toUpperCase(Locale.ROOT);
        Relationship relationship = relationshipRepository.findById(normalized)
                .orElseThrow(() -> ApiException.notFound("RELATIONSHIP_NOT_FOUND",
                        "Relationship '" + normalized + "' does not exist."));
        return relationship.getName();
    }

    @Override
    @Transactional
    public ClassInfo lockAndGetClass(String academicYear, Integer standardId, String section) {
        return studentClassRepository.findForUpdate(academicYear, standardId, section)
                .map(this::toClassInfo)
                .orElseThrow(() -> ApiException.notFound("STUDENT_CLASS_NOT_FOUND",
                        "Class not found for academicYear='" + academicYear
                                + "', standardId=" + standardId + ", section='" + section + "'."));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ClassInfo> findClass(String academicYear, Integer standardId, String section) {
        return studentClassRepository.findWithStandard(academicYear, standardId, section)
                .map(this::toClassInfo);
    }

    @Override
    @Transactional(readOnly = true)
    public ClassInfo getClassById(Integer classId) {
        return studentClassRepository.findDetailedById(classId)
                .map(this::toClassInfo)
                .orElseThrow(() -> ApiException.notFound("STUDENT_CLASS_NOT_FOUND",
                        "Class id=" + classId + " does not exist."));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassInfo> findClassesByAcademicYears(Collection<String> academicYears) {
        if (academicYears.isEmpty()) {
            return List.of();
        }
        return studentClassRepository.findWithStandardByAcademicYears(academicYears).stream()
                .map(this::toClassInfo)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BigDecimal> findStandardFee(Integer standardId, String academicYear) {
        return feeStructureRepository.findByStandardIdAndAcademicYearName(standardId, academicYear)
                .map(StandardFeeStructure::getAmount);
    }

    @Override
    @Transactional(readOnly = true)
    public FeeItemInfo getActivityForAcademicYear(Integer activityId, String academicYear) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> ApiException.notFound("ACTIVITY_NOT_FOUND",
                        "Activity id=" + activityId + " does not exist."));
        if (!academicYear.equals(activity.getAcademicYear().getName())) {
            throw ApiException.unprocessable("ACTIVITY_YEAR_MISMATCH",
                    "Activity id=" + activityId + " belongs to academic year '"
                            + activity.getAcademicYear().getName() + "', not '" + academicYear + "'.");
        }
        return toFeeItemInfo(activity);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, FeeItemInfo> findActivitiesByIds(Collection<Integer> activityIds) {
        if (activityIds.isEmpty()) {
            return Map.of();
        }
        return activityRepository.findAllById(activityIds).stream()
                .collect(Collectors.toMap(Activity::getId, this::toFeeItemInfo));
    }

    @Override
    @Transactional(readOnly = true)
    public FeeItemInfo getScholarshipForAcademicYear(Integer scholarshipId, String academicYear) {
        Scholarship scholarship = scholarshipRepository.findById(scholarshipId)
                .orElseThrow(() -> ApiException.notFound("SCHOLARSHIP_NOT_FOUND",
                        "Scholarship id=" + scholarshipId + " does not exist."));
        if (!academicYear.equals(scholarship.getAcademicYear().getName())) {
            throw ApiException.unprocessable("SCHOLARSHIP_YEAR_MISMATCH",
                    "Scholarship id=" + scholarshipId + " belongs to academic year '"
                            + scholarship.getAcademicYear().getName() + "', not '" + academicYear + "'.");
        }
        return toFeeItemInfo(scholarship);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, FeeItemInfo> findScholarshipsByIds(Collection<Integer> scholarshipIds) {
        if (scholarshipIds.isEmpty()) {
            return Map.of();
        }
        return scholarshipRepository.findAllById(scholarshipIds).stream()
                .collect(Collectors.toMap(Scholarship::getId, this::toFeeItemInfo));
    }

    @Override
    @Transactional(readOnly = true)
    public AccountContactInfo verifyTeacherForSignup(String email, String phoneNumber) {
        return ContactMatchSupport.verifyForSignup(
                "teacher",
                email,
                phoneNumber,
                teacherRepository::findByEmail,
                teacherRepository::findByPhoneNumber,
                Teacher::getId,
                Teacher::getUserId,
                Teacher::getEmail,
                Teacher::getPhoneNumber
        );
    }

    @Override
    @Transactional
    public void linkTeacherAccount(Integer teacherId, Integer userId) {
        int updated = teacherRepository.linkUserAccount(teacherId, userId);
        if (updated == 0) {
            throw ApiException.conflict("ALREADY_REGISTERED",
                    "Teacher id=" + teacherId + " is already linked to a user account.");
        }
    }

    private ClassInfo toClassInfo(StudentClass sc) {
        return new ClassInfo(
                sc.getId(),
                sc.getAcademicYear().getName(),
                sc.getStandard().getId(),
                sc.getStandard().getName(),
                sc.getSection(),
                sc.getCapacity()
        );
    }

    private FeeItemInfo toFeeItemInfo(Activity a) {
        return new FeeItemInfo(a.getId(), a.getName(), a.getAcademicYear().getName(), a.getAmount());
    }

    private FeeItemInfo toFeeItemInfo(Scholarship s) {
        return new FeeItemInfo(s.getId(), s.getName(), s.getAcademicYear().getName(), s.getAmount());
    }
}

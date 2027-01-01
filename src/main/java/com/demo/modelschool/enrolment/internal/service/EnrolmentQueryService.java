package com.demo.modelschool.enrolment.internal.service;

import com.demo.modelschool.academic.AcademicApi;
import com.demo.modelschool.academic.ClassInfo;
import com.demo.modelschool.academic.FeeItemInfo;
import com.demo.modelschool.common.ApiException;
import com.demo.modelschool.common.PageResponse;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.ActivitySummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.ClassSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.FeeSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.GuardianSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.InstalmentSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.ReadinessSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.ScholarshipSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentSummaryResponse;
import com.demo.modelschool.enrolment.internal.dto.StudentEnrolmentsResponse;
import com.demo.modelschool.enrolment.internal.dto.StudentEnrolmentsResponse.YearlyEnrolmentView;
import com.demo.modelschool.enrolment.internal.entity.StudentActivity;
import com.demo.modelschool.enrolment.internal.entity.StudentEnrolment;
import com.demo.modelschool.enrolment.internal.entity.StudentFee;
import com.demo.modelschool.enrolment.internal.entity.StudentFeeInstalment;
import com.demo.modelschool.enrolment.internal.entity.StudentScholarship;
import com.demo.modelschool.enrolment.internal.repository.StudentActivityRepository;
import com.demo.modelschool.enrolment.internal.repository.StudentEnrolmentRepository;
import com.demo.modelschool.enrolment.internal.repository.StudentFeeInstalmentRepository;
import com.demo.modelschool.enrolment.internal.repository.StudentFeeRepository;
import com.demo.modelschool.enrolment.internal.repository.StudentScholarshipRepository;
import com.demo.modelschool.student.StudentApi;
import com.demo.modelschool.student.StudentInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrolmentQueryService {

    private final AcademicApi academicApi;
    private final StudentApi studentApi;
    private final StudentEnrolmentRepository studentEnrolmentRepository;
    private final StudentActivityRepository studentActivityRepository;
    private final StudentScholarshipRepository studentScholarshipRepository;
    private final StudentFeeRepository studentFeeRepository;
    private final StudentFeeInstalmentRepository studentFeeInstalmentRepository;

    public StudentEnrolmentsResponse getStudentEnrolments(Integer studentId, String academicYearFilter) {
        StudentInfo student = studentApi.getStudent(studentId);
        List<GuardianSummary> guardians = loadGuardians(studentId);

        List<StudentEnrolment> enrolments;
        if (academicYearFilter != null && !academicYearFilter.isBlank()) {
            String year = academicYearFilter.trim();
            enrolments = studentEnrolmentRepository.findByIdStudentIdAndIdAcademicYear(studentId, year)
                    .map(List::of)
                    .orElse(List.of());
        } else {
            enrolments = studentEnrolmentRepository.findByIdStudentIdOrderByIdAcademicYearDesc(studentId);
        }

        if (enrolments.isEmpty()) {
            return new StudentEnrolmentsResponse(
                    student.id(), student.firstName(), student.middleName(), student.lastName(),
                    student.email(), student.phoneNumber(),
                    guardians, List.of()
            );
        }

        Set<String> years = enrolments.stream()
                .map(e -> e.getId().getAcademicYear())
                .collect(Collectors.toSet());

        Map<ClassKey, ClassInfo> classesByKey = academicApi.findClassesByAcademicYears(years)
                .stream()
                .collect(Collectors.toMap(
                        c -> new ClassKey(c.academicYear(), c.standardId(), c.section()),
                        c -> c
                ));

        List<StudentActivity> studentActivities = studentActivityRepository.findByIdStudentId(studentId);
        Map<Integer, FeeItemInfo> activitiesById = academicApi.findActivitiesByIds(
                studentActivities.stream().map(sa -> sa.getId().getActivityId()).toList()
        );
        Map<String, List<ActivitySummary>> activitiesByYear = new HashMap<>();
        for (StudentActivity sa : studentActivities) {
            FeeItemInfo a = activitiesById.get(sa.getId().getActivityId());
            if (a != null) {
                activitiesByYear.computeIfAbsent(sa.getAcademicYear(), k -> new ArrayList<>())
                        .add(new ActivitySummary(a.id(), a.name(), a.amount()));
            }
        }

        List<StudentScholarship> studentScholarships = studentScholarshipRepository.findByIdStudentId(studentId);
        Map<Integer, FeeItemInfo> scholarshipsById = academicApi.findScholarshipsByIds(
                studentScholarships.stream().map(ss -> ss.getId().getScholarshipId()).toList()
        );
        Map<String, List<ScholarshipSummary>> scholarshipsByYear = new HashMap<>();
        for (StudentScholarship ss : studentScholarships) {
            FeeItemInfo s = scholarshipsById.get(ss.getId().getScholarshipId());
            if (s != null) {
                scholarshipsByYear.computeIfAbsent(ss.getAcademicYear(), k -> new ArrayList<>())
                        .add(new ScholarshipSummary(s.id(), s.name(), s.amount()));
            }
        }

        List<StudentFee> fees = studentFeeRepository.findByStudentId(studentId);
        Map<String, StudentFee> feesByYear = fees.stream()
                .collect(Collectors.toMap(StudentFee::getAcademicYear, f -> f));
        Map<Integer, List<StudentFeeInstalment>> instalmentsByFeeId = loadInstalmentsByFeeIds(
                fees.stream().map(StudentFee::getId).toList()
        );

        boolean hasGuardian = !guardians.isEmpty();
        List<YearlyEnrolmentView> views = new ArrayList<>(enrolments.size());
        for (StudentEnrolment e : enrolments) {
            String year = e.getId().getAcademicYear();
            ClassInfo sc = classesByKey.get(new ClassKey(year, e.getStandardId(), e.getSection()));
            List<ActivitySummary> actList = activitiesByYear.getOrDefault(year, List.of());
            List<ScholarshipSummary> schList = scholarshipsByYear.getOrDefault(year, List.of());
            StudentFee fee = feesByYear.get(year);

            BigDecimal standardFee = academicApi.findStandardFee(e.getStandardId(), year).orElse(null);

            FeeSummary feeSummary = buildFeeSummary(fee, standardFee, actList, schList, instalmentsByFeeId);
            ReadinessSummary readiness = buildReadiness(hasGuardian, feeSummary);

            views.add(new YearlyEnrolmentView(
                    year,
                    toClassSummary(sc, year, e.getStandardId(), e.getSection()),
                    actList,
                    schList,
                    feeSummary,
                    readiness
            ));
        }

        return new StudentEnrolmentsResponse(
                student.id(), student.firstName(), student.middleName(), student.lastName(),
                student.email(), student.phoneNumber(),
                guardians, views
        );
    }

    public EnrolmentResponse getSingleEnrolment(Integer studentId, String academicYear) {
        String year = academicYear.trim();
        StudentInfo student = studentApi.getStudent(studentId);
        StudentEnrolment enrolment = studentEnrolmentRepository
                .findByIdStudentIdAndIdAcademicYear(studentId, year)
                .orElseThrow(() -> ApiException.notFound("ENROLMENT_NOT_FOUND",
                        "Enrolment not found for studentId=" + studentId + " and academicYear='" + year + "'."));

        List<GuardianSummary> guardians = loadGuardians(studentId);
        Optional<ClassInfo> scOpt = academicApi.findClass(year, enrolment.getStandardId(), enrolment.getSection());

        List<StudentActivity> saList = studentActivityRepository.findByIdStudentIdAndAcademicYear(studentId, year);
        List<ActivitySummary> activities = academicApi.findActivitiesByIds(
                        saList.stream().map(sa -> sa.getId().getActivityId()).toList()
                ).values().stream()
                .map(a -> new ActivitySummary(a.id(), a.name(), a.amount()))
                .toList();

        List<StudentScholarship> ssList = studentScholarshipRepository.findByIdStudentIdAndAcademicYear(studentId, year);
        List<ScholarshipSummary> scholarships = academicApi.findScholarshipsByIds(
                        ssList.stream().map(ss -> ss.getId().getScholarshipId()).toList()
                ).values().stream()
                .map(s -> new ScholarshipSummary(s.id(), s.name(), s.amount()))
                .toList();

        StudentFee fee = studentFeeRepository.findByStudentIdAndAcademicYear(studentId, year).orElse(null);
        Map<Integer, List<StudentFeeInstalment>> instalmentsByFeeId = fee == null ? Map.of() :
                Map.of(fee.getId(), studentFeeInstalmentRepository.findByStudentFeeIdOrderByInstalmentNoAsc(fee.getId()));

        BigDecimal standardFee = academicApi.findStandardFee(enrolment.getStandardId(), year).orElse(null);

        FeeSummary feeSummary = buildFeeSummary(fee, standardFee, activities, scholarships, instalmentsByFeeId);
        ReadinessSummary readiness = buildReadiness(!guardians.isEmpty(), feeSummary);

        return new EnrolmentResponse(
                student.id(),
                student.firstName(),
                student.middleName(),
                student.lastName(),
                student.email(),
                student.phoneNumber(),
                toClassSummary(scOpt.orElse(null), year, enrolment.getStandardId(), enrolment.getSection()),
                guardians,
                activities,
                scholarships,
                feeSummary,
                readiness
        );
    }

    public PageResponse<EnrolmentSummaryResponse> searchEnrolments(
            String academicYear,
            Integer standardId,
            String section,
            boolean incompleteOnly,
            Pageable pageable
    ) {
        String normalizedYear = blankToNull(academicYear);
        String normalizedSection = blankToNull(section);

        Page<StudentEnrolment> page = studentEnrolmentRepository.search(
                normalizedYear, standardId, normalizedSection, incompleteOnly, pageable
        );

        if (page.isEmpty()) {
            return PageResponse.from(page.map(e -> null));
        }

        List<StudentEnrolment> rows = page.getContent();
        Set<Integer> studentIds = rows.stream().map(e -> e.getId().getStudentId()).collect(Collectors.toSet());
        Set<String> years = rows.stream().map(e -> e.getId().getAcademicYear()).collect(Collectors.toSet());

        Map<Integer, StudentInfo> studentsById = studentApi.findStudentsByIds(studentIds);
        Set<Integer> studentsWithGuardian = studentApi.findStudentIdsWithGuardian(studentIds);
        Map<ClassKey, ClassInfo> classesByKey = academicApi.findClassesByAcademicYears(years)
                .stream()
                .collect(Collectors.toMap(
                        c -> new ClassKey(c.academicYear(), c.standardId(), c.section()),
                        c -> c
                ));

        List<StudentFee> fees = studentFeeRepository.findByStudentIdIn(studentIds);
        Map<StudentYearKey, StudentFee> feesByKey = fees.stream()
                .collect(Collectors.toMap(f -> new StudentYearKey(f.getStudentId(), f.getAcademicYear()), f -> f));
        Map<Integer, List<StudentFeeInstalment>> instalmentsByFeeId = loadInstalmentsByFeeIds(
                fees.stream().map(StudentFee::getId).toList()
        );

        Page<EnrolmentSummaryResponse> mapped = page.map(e -> {
            Integer sid = e.getId().getStudentId();
            String year = e.getId().getAcademicYear();
            StudentInfo s = studentsById.get(sid);
            ClassInfo sc = classesByKey.get(new ClassKey(year, e.getStandardId(), e.getSection()));
            StudentFee fee = feesByKey.get(new StudentYearKey(sid, year));

            BigDecimal totalFees = fee != null ? fee.getTotalFees() : null;
            BigDecimal totalPaid = BigDecimal.ZERO;
            BigDecimal dueAmount = null;
            String feeStatus = "NOT_GENERATED";
            if (fee != null) {
                totalPaid = instalmentsByFeeId.getOrDefault(fee.getId(), List.of()).stream()
                        .map(StudentFeeInstalment::getAmountPaid)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                dueAmount = totalFees.subtract(totalPaid);
                feeStatus = computeFeeStatus(totalPaid, dueAmount);
            }

            boolean hasGuardian = studentsWithGuardian.contains(sid);
            List<String> pendingSteps = buildPendingSteps(hasGuardian, fee != null);

            return new EnrolmentSummaryResponse(
                    sid,
                    s != null ? s.firstName() : null,
                    s != null ? s.middleName() : null,
                    s != null ? s.lastName() : null,
                    s != null ? s.email() : null,
                    s != null ? s.phoneNumber() : null,
                    year,
                    e.getStandardId(),
                    sc != null ? sc.standardName() : null,
                    e.getSection(),
                    totalFees,
                    fee != null ? totalPaid : null,
                    dueAmount,
                    hasGuardian,
                    feeStatus,
                    pendingSteps
            );
        });

        return PageResponse.from(mapped);
    }

    private List<GuardianSummary> loadGuardians(Integer studentId) {
        return studentApi.getGuardiansForStudent(studentId).stream()
                .map(g -> new GuardianSummary(g.id(), g.name(), g.email(), g.phoneNumber(), g.relationshipName()))
                .toList();
    }

    private Map<Integer, List<StudentFeeInstalment>> loadInstalmentsByFeeIds(Collection<Integer> feeIds) {
        if (feeIds.isEmpty()) {
            return Map.of();
        }
        return studentFeeInstalmentRepository.findByStudentFeeIdInOrderByInstalmentNoAsc(feeIds)
                .stream()
                .collect(Collectors.groupingBy(i -> i.getStudentFee().getId()));
    }

    private FeeSummary buildFeeSummary(
            StudentFee fee,
            BigDecimal standardFeeAmount,
            List<ActivitySummary> activities,
            List<ScholarshipSummary> scholarships,
            Map<Integer, List<StudentFeeInstalment>> instalmentsByFeeId
    ) {
        if (fee == null) {
            return null;
        }
        BigDecimal activitiesTotal = activities.stream()
                .map(ActivitySummary::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal scholarshipsTotal = scholarships.stream()
                .map(ScholarshipSummary::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        boolean manualOverride = standardFeeAmount != null
                && fee.getTotalFees().compareTo(standardFeeAmount.add(activitiesTotal).subtract(scholarshipsTotal)) != 0;

        List<InstalmentSummary> instalments = instalmentsByFeeId.getOrDefault(fee.getId(), List.of()).stream()
                .map(i -> new InstalmentSummary(i.getInstalmentNo(), i.getAmountPaid()))
                .toList();
        BigDecimal totalPaid = instalments.stream()
                .map(InstalmentSummary::amountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal dueAmount = fee.getTotalFees().subtract(totalPaid);
        boolean isCleared = dueAmount.compareTo(BigDecimal.ZERO) <= 0;

        return new FeeSummary(
                fee.getId(),
                fee.getAcademicYear(),
                standardFeeAmount,
                activitiesTotal,
                scholarshipsTotal,
                fee.getTotalFees(),
                manualOverride,
                totalPaid,
                dueAmount,
                isCleared,
                fee.getNextInstalmentOn(),
                fee.getRemarks(),
                instalments
        );
    }

    private ReadinessSummary buildReadiness(boolean hasGuardian, FeeSummary feeSummary) {
        String feeStatus = feeSummary == null ? "NOT_GENERATED"
                : computeFeeStatus(feeSummary.totalPaid(), feeSummary.dueAmount());
        return new ReadinessSummary(hasGuardian, feeStatus, buildPendingSteps(hasGuardian, feeSummary != null));
    }

    private String computeFeeStatus(BigDecimal totalPaid, BigDecimal dueAmount) {
        if (dueAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return "CLEARED";
        }
        if (totalPaid.compareTo(BigDecimal.ZERO) > 0) {
            return "PARTIALLY_PAID";
        }
        return "UNPAID";
    }

    private List<String> buildPendingSteps(boolean hasGuardian, boolean hasFeeLedger) {
        List<String> steps = new ArrayList<>();
        if (!hasGuardian) {
            steps.add("GUARDIAN_DETAILS");
        }
        if (!hasFeeLedger) {
            steps.add("FEE_GENERATION");
        }
        return steps;
    }

    private ClassSummary toClassSummary(ClassInfo sc, String year, Integer standardId, String section) {
        return new ClassSummary(
                sc != null ? sc.id() : null,
                year,
                standardId,
                sc != null ? sc.standardName() : null,
                section
        );
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record ClassKey(String academicYear, Integer standardId, String section) {}

    private record StudentYearKey(Integer studentId, String academicYear) {}
}

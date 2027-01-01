package com.demo.modelschool.enrolment.internal.service;

import com.demo.modelschool.academic.AcademicApi;
import com.demo.modelschool.academic.ClassInfo;
import com.demo.modelschool.academic.FeeItemInfo;
import com.demo.modelschool.common.ApiException;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentRequest;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentRequest.FeeRequest;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentRequest.GuardianAssignmentRequest;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentRequest.NewGuardianRequest;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.ActivitySummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.ClassSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.FeeSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.GuardianSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.InstalmentSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.ReadinessSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.ScholarshipSummary;
import com.demo.modelschool.enrolment.internal.dto.ReEnrolRequest;
import com.demo.modelschool.enrolment.internal.dto.TransferEnrolmentRequest;
import com.demo.modelschool.enrolment.internal.entity.StudentActivity;
import com.demo.modelschool.enrolment.internal.entity.StudentActivityId;
import com.demo.modelschool.enrolment.internal.entity.StudentEnrolment;
import com.demo.modelschool.enrolment.internal.entity.StudentEnrolmentId;
import com.demo.modelschool.enrolment.internal.entity.StudentFee;
import com.demo.modelschool.enrolment.internal.entity.StudentFeeInstalment;
import com.demo.modelschool.enrolment.internal.entity.StudentScholarship;
import com.demo.modelschool.enrolment.internal.entity.StudentScholarshipId;
import com.demo.modelschool.enrolment.internal.repository.StudentActivityRepository;
import com.demo.modelschool.enrolment.internal.repository.StudentEnrolmentRepository;
import com.demo.modelschool.enrolment.internal.repository.StudentFeeInstalmentRepository;
import com.demo.modelschool.enrolment.internal.repository.StudentFeeRepository;
import com.demo.modelschool.enrolment.internal.repository.StudentScholarshipRepository;
import com.demo.modelschool.student.CreateGuardianCommand;
import com.demo.modelschool.student.GuardianInfo;
import com.demo.modelschool.student.LinkGuardianCommand;
import com.demo.modelschool.student.StudentApi;
import com.demo.modelschool.student.StudentInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EnrolmentService {

    private final AcademicApi academicApi;
    private final StudentApi studentApi;
    private final StudentEnrolmentRepository studentEnrolmentRepository;
    private final StudentActivityRepository studentActivityRepository;
    private final StudentScholarshipRepository studentScholarshipRepository;
    private final StudentFeeRepository studentFeeRepository;
    private final StudentFeeInstalmentRepository studentFeeInstalmentRepository;
    private final EnrolmentQueryService enrolmentQueryService;

    @Transactional
    public EnrolmentResponse enrol(EnrolmentRequest request) {
        String academicYear = request.enrolment().academicYear().trim();
        Integer standardId = request.enrolment().standardId();
        String section = request.enrolment().section().trim();

        academicApi.requireAcademicYearExists(academicYear);
        ClassInfo studentClass = lockClassWithCapacity(academicYear, standardId, section);

        PreparedYearlyData prepared = prepareYearlyData(
                academicYear, standardId, request.activityIds(), request.scholarshipIds(), request.fee()
        );
        List<LinkGuardianCommand> guardianCommands = toGuardianCommands(request.guardians());
        studentApi.validateGuardianCommands(guardianCommands);

        StudentInfo student = studentApi.createStudent(
                request.student().firstName(),
                request.student().middleName(),
                request.student().lastName(),
                request.student().email(),
                request.student().phoneNumber()
        );
        List<GuardianSummary> guardianSummaries = studentApi
                .validateAndLinkGuardians(student.id(), guardianCommands).stream()
                .map(g -> new GuardianSummary(g.id(), g.name(), g.email(), g.phoneNumber(), g.relationshipName()))
                .toList();

        return persistYearlyEnrolment(student, studentClass, guardianSummaries, prepared);
    }

    @Transactional
    public EnrolmentResponse reEnrol(Integer studentId, ReEnrolRequest request) {
        String academicYear = request.academicYear().trim();
        Integer standardId = request.standardId();
        String section = request.section().trim();

        StudentInfo student = studentApi.getStudent(studentId);
        academicApi.requireAcademicYearExists(academicYear);

        if (studentEnrolmentRepository.existsById(new StudentEnrolmentId(studentId, academicYear))) {
            throw ApiException.conflict("ENROLMENT_ALREADY_EXISTS",
                    "Student id=" + studentId + " is already enrolled in academic year '" + academicYear + "'.");
        }

        ClassInfo studentClass = lockClassWithCapacity(academicYear, standardId, section);
        PreparedYearlyData prepared = prepareYearlyData(
                academicYear, standardId, request.activityIds(), request.scholarshipIds(), request.fee()
        );

        List<GuardianSummary> guardianSummaries = studentApi.getGuardiansForStudent(studentId).stream()
                .map(g -> new GuardianSummary(g.id(), g.name(), g.email(), g.phoneNumber(), g.relationshipName()))
                .toList();

        return persistYearlyEnrolment(student, studentClass, guardianSummaries, prepared);
    }

    @Transactional
    public EnrolmentResponse transfer(Integer studentId, String academicYear, TransferEnrolmentRequest request) {
        String year = academicYear.trim();
        Integer newStandardId = request.standardId();
        String newSection = request.section().trim();

        StudentEnrolment enrolment = studentEnrolmentRepository
                .findByIdStudentIdAndIdAcademicYear(studentId, year)
                .orElseThrow(() -> ApiException.notFound("ENROLMENT_NOT_FOUND",
                        "Enrolment not found for studentId=" + studentId + " and academicYear='" + year + "'."));

        boolean standardChanged = !enrolment.getStandardId().equals(newStandardId);
        boolean sectionChanged = !enrolment.getSection().equals(newSection);
        if (!standardChanged && !sectionChanged) {
            return enrolmentQueryService.getSingleEnrolment(studentId, year);
        }

        lockClassWithCapacity(year, newStandardId, newSection);

        if (Boolean.TRUE.equals(request.recalculateFee()) && standardChanged) {
            StudentFee fee = studentFeeRepository.findByStudentIdAndAcademicYear(studentId, year).orElse(null);
            if (fee != null) {
                BigDecimal newStdFee = academicApi.findStandardFee(newStandardId, year)
                        .orElseThrow(() -> ApiException.unprocessable("FEE_STRUCTURE_NOT_FOUND",
                                "No standard fee structure configured for standardId=" + newStandardId
                                        + " and academicYear='" + year + "'."));

                List<Integer> actIds = studentActivityRepository.findByIdStudentIdAndAcademicYear(studentId, year)
                        .stream().map(sa -> sa.getId().getActivityId()).toList();
                BigDecimal activitiesTotal = academicApi.findActivitiesByIds(actIds).values().stream()
                        .map(FeeItemInfo::amount).reduce(BigDecimal.ZERO, BigDecimal::add);

                List<Integer> schIds = studentScholarshipRepository.findByIdStudentIdAndAcademicYear(studentId, year)
                        .stream().map(ss -> ss.getId().getScholarshipId()).toList();
                BigDecimal scholarshipsTotal = academicApi.findScholarshipsByIds(schIds).values().stream()
                        .map(FeeItemInfo::amount).reduce(BigDecimal.ZERO, BigDecimal::add);

                BigDecimal newTotal = newStdFee.add(activitiesTotal).subtract(scholarshipsTotal);
                if (newTotal.compareTo(BigDecimal.ZERO) < 0) {
                    throw ApiException.unprocessable("INVALID_FEE_TOTAL",
                            "Recalculated total fees (" + newTotal + ") cannot be negative.");
                }

                BigDecimal totalPaid = studentFeeInstalmentRepository
                        .findByStudentFeeIdOrderByInstalmentNoAsc(fee.getId()).stream()
                        .map(StudentFeeInstalment::getAmountPaid)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                if (newTotal.compareTo(totalPaid) < 0) {
                    throw ApiException.unprocessable("FEE_BELOW_PAID_AMOUNT",
                            "Recalculated total fees (" + newTotal + ") is below already paid amount (" + totalPaid + ").");
                }

                fee.setTotalFees(newTotal);
                if (newTotal.compareTo(totalPaid) == 0) {
                    fee.setNextInstalmentOn(null);
                }
                String note = trimToNull(request.remarks());
                String updateNote = note != null ? note : "Fee recalculated after standard transfer";
                String combined = fee.getRemarks() == null ? updateNote : fee.getRemarks() + " | " + updateNote;
                fee.setRemarks(combined.length() > 500 ? combined.substring(0, 500) : combined);
                studentFeeRepository.saveAndFlush(fee);
            }
        } else if (trimToNull(request.remarks()) != null) {
            studentFeeRepository.findByStudentIdAndAcademicYear(studentId, year).ifPresent(fee -> {
                String combined = fee.getRemarks() == null
                        ? request.remarks().trim()
                        : fee.getRemarks() + " | " + request.remarks().trim();
                fee.setRemarks(combined.length() > 500 ? combined.substring(0, 500) : combined);
                studentFeeRepository.saveAndFlush(fee);
            });
        }

        enrolment.setStandardId(newStandardId);
        enrolment.setSection(newSection);
        studentEnrolmentRepository.saveAndFlush(enrolment);

        return enrolmentQueryService.getSingleEnrolment(studentId, year);
    }

    private ClassInfo lockClassWithCapacity(String academicYear, Integer standardId, String section) {
        ClassInfo studentClass = academicApi.lockAndGetClass(academicYear, standardId, section);
        long enrolledCount = studentEnrolmentRepository
                .countByIdAcademicYearAndStandardIdAndSection(academicYear, standardId, section);
        if (enrolledCount >= studentClass.capacity()) {
            throw ApiException.conflict("CLASS_FULL",
                    "Class '" + studentClass.standardName() + " - " + section + "' (" + academicYear
                            + ") is at capacity (" + enrolledCount + "/" + studentClass.capacity() + ").");
        }
        return studentClass;
    }

    private PreparedYearlyData prepareYearlyData(
            String academicYear,
            Integer standardId,
            List<Integer> activityIds,
            List<Integer> scholarshipIds,
            FeeRequest feeRequest
    ) {
        Optional<BigDecimal> standardFeeOpt = academicApi.findStandardFee(standardId, academicYear);
        List<FeeItemInfo> activities = resolveActivities(activityIds, academicYear);
        List<FeeItemInfo> scholarships = resolveScholarships(scholarshipIds, academicYear);

        BigDecimal standardFeeAmount = standardFeeOpt.orElse(BigDecimal.ZERO);
        BigDecimal activitiesTotal = activities.stream()
                .map(FeeItemInfo::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal scholarshipsTotal = scholarships.stream()
                .map(FeeItemInfo::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        boolean manualOverride = feeRequest != null && feeRequest.totalFees() != null;
        BigDecimal totalFees;
        if (manualOverride) {
            totalFees = feeRequest.totalFees();
        } else {
            if (standardFeeOpt.isEmpty()) {
                throw ApiException.unprocessable("FEE_STRUCTURE_NOT_FOUND",
                        "No standard fee structure configured for standardId=" + standardId
                                + " and academicYear='" + academicYear + "'.");
            }
            totalFees = standardFeeAmount.add(activitiesTotal).subtract(scholarshipsTotal);
            if (totalFees.compareTo(BigDecimal.ZERO) < 0) {
                throw ApiException.unprocessable("INVALID_FEE_TOTAL",
                        "Calculated total fees (" + totalFees + ") cannot be negative.");
            }
        }

        BigDecimal initialPayment = feeRequest != null ? feeRequest.initialPayment() : null;
        if (initialPayment != null && initialPayment.compareTo(totalFees) > 0) {
            throw ApiException.unprocessable("OVERPAYMENT",
                    "Initial payment (" + initialPayment + ") exceeds total fees (" + totalFees + ").");
        }

        LocalDate nextInstalmentOn = feeRequest != null ? feeRequest.nextInstalmentOn() : null;
        if (initialPayment != null && initialPayment.compareTo(totalFees) == 0) {
            nextInstalmentOn = null;
        }

        String remarks = feeRequest != null ? trimToNull(feeRequest.remarks()) : null;
        if (manualOverride && standardFeeOpt.isPresent()) {
            BigDecimal calculated = standardFeeAmount.add(activitiesTotal).subtract(scholarshipsTotal);
            if (totalFees.compareTo(calculated) != 0) {
                String note = "Manual fee override (calculated: " + calculated.toPlainString() + ")";
                remarks = remarks == null ? note : remarks + " | " + note;
                if (remarks.length() > 500) {
                    remarks = remarks.substring(0, 500);
                }
            }
        }

        return new PreparedYearlyData(
                standardFeeOpt.orElse(null),
                activities,
                scholarships,
                activitiesTotal,
                scholarshipsTotal,
                totalFees,
                manualOverride,
                initialPayment,
                nextInstalmentOn,
                remarks
        );
    }

    private EnrolmentResponse persistYearlyEnrolment(
            StudentInfo student,
            ClassInfo studentClass,
            List<GuardianSummary> guardianSummaries,
            PreparedYearlyData data
    ) {
        String academicYear = studentClass.academicYear();

        StudentEnrolment enrolment = new StudentEnrolment();
        enrolment.setId(new StudentEnrolmentId(student.id(), academicYear));
        enrolment.setStandardId(studentClass.standardId());
        enrolment.setSection(studentClass.section());
        studentEnrolmentRepository.save(enrolment);

        List<ActivitySummary> activitySummaries = new ArrayList<>();
        for (FeeItemInfo activity : data.activities()) {
            studentActivityRepository.save(new StudentActivity(
                    new StudentActivityId(student.id(), activity.id()),
                    academicYear
            ));
            activitySummaries.add(new ActivitySummary(activity.id(), activity.name(), activity.amount()));
        }

        List<ScholarshipSummary> scholarshipSummaries = new ArrayList<>();
        for (FeeItemInfo scholarship : data.scholarships()) {
            studentScholarshipRepository.save(new StudentScholarship(
                    new StudentScholarshipId(student.id(), scholarship.id()),
                    academicYear
            ));
            scholarshipSummaries.add(new ScholarshipSummary(
                    scholarship.id(), scholarship.name(), scholarship.amount()
            ));
        }

        StudentFee studentFee = new StudentFee();
        studentFee.setStudentId(student.id());
        studentFee.setAcademicYear(academicYear);
        studentFee.setTotalFees(data.totalFees());
        studentFee.setNextInstalmentOn(data.nextInstalmentOn());
        studentFee.setRemarks(data.remarks());
        studentFee = studentFeeRepository.save(studentFee);

        List<InstalmentSummary> instalments = new ArrayList<>();
        BigDecimal totalPaid = BigDecimal.ZERO;
        if (data.initialPayment() != null) {
            StudentFeeInstalment instalment = new StudentFeeInstalment();
            instalment.setStudentFee(studentFee);
            instalment.setInstalmentNo(1);
            instalment.setAmountPaid(data.initialPayment());
            studentFeeInstalmentRepository.save(instalment);
            instalments.add(new InstalmentSummary(1, data.initialPayment()));
            totalPaid = data.initialPayment();
        }

        BigDecimal dueAmount = data.totalFees().subtract(totalPaid);
        boolean isCleared = dueAmount.compareTo(BigDecimal.ZERO) <= 0;
        String feeStatus = isCleared ? "CLEARED"
                : totalPaid.compareTo(BigDecimal.ZERO) > 0 ? "PARTIALLY_PAID" : "UNPAID";

        List<String> pendingSteps = new ArrayList<>();
        if (guardianSummaries.isEmpty()) {
            pendingSteps.add("GUARDIAN_DETAILS");
        }

        return new EnrolmentResponse(
                student.id(),
                student.firstName(),
                student.middleName(),
                student.lastName(),
                student.email(),
                student.phoneNumber(),
                new ClassSummary(
                        studentClass.id(),
                        academicYear,
                        studentClass.standardId(),
                        studentClass.standardName(),
                        studentClass.section()
                ),
                guardianSummaries,
                activitySummaries,
                scholarshipSummaries,
                new FeeSummary(
                        studentFee.getId(),
                        academicYear,
                        data.standardFeeAmount(),
                        data.activitiesTotal(),
                        data.scholarshipsTotal(),
                        data.totalFees(),
                        data.manualOverride(),
                        totalPaid,
                        dueAmount,
                        isCleared,
                        data.nextInstalmentOn(),
                        data.remarks(),
                        instalments
                ),
                new ReadinessSummary(!guardianSummaries.isEmpty(), feeStatus, pendingSteps)
        );
    }

    private List<FeeItemInfo> resolveActivities(List<Integer> activityIds, String academicYear) {
        if (activityIds == null || activityIds.isEmpty()) {
            return List.of();
        }
        Set<Integer> uniqueIds = new LinkedHashSet<>(activityIds);
        List<FeeItemInfo> result = new ArrayList<>(uniqueIds.size());
        for (Integer id : uniqueIds) {
            result.add(academicApi.getActivityForAcademicYear(id, academicYear));
        }
        return result;
    }

    private List<FeeItemInfo> resolveScholarships(List<Integer> scholarshipIds, String academicYear) {
        if (scholarshipIds == null || scholarshipIds.isEmpty()) {
            return List.of();
        }
        Set<Integer> uniqueIds = new LinkedHashSet<>(scholarshipIds);
        List<FeeItemInfo> result = new ArrayList<>(uniqueIds.size());
        for (Integer id : uniqueIds) {
            result.add(academicApi.getScholarshipForAcademicYear(id, academicYear));
        }
        return result;
    }

    private List<LinkGuardianCommand> toGuardianCommands(List<GuardianAssignmentRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }
        List<LinkGuardianCommand> commands = new ArrayList<>(requests.size());
        for (GuardianAssignmentRequest r : requests) {
            CreateGuardianCommand ng = null;
            if (r.newGuardian() != null) {
                NewGuardianRequest g = r.newGuardian();
                ng = new CreateGuardianCommand(
                        g.name(), g.email(), g.phoneNumber(),
                        g.addressLine1(), g.addressLine2(), g.addressLine3(),
                        g.district(), g.state(), g.pinCode()
                );
            }
            commands.add(new LinkGuardianCommand(r.guardianId(), ng, r.relationshipName()));
        }
        return commands;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record PreparedYearlyData(
            BigDecimal standardFeeAmount,
            List<FeeItemInfo> activities,
            List<FeeItemInfo> scholarships,
            BigDecimal activitiesTotal,
            BigDecimal scholarshipsTotal,
            BigDecimal totalFees,
            boolean manualOverride,
            BigDecimal initialPayment,
            LocalDate nextInstalmentOn,
            String remarks
    ) {}
}

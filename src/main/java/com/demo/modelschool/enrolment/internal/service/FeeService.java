package com.demo.modelschool.enrolment.internal.service;

import com.demo.modelschool.academic.AcademicApi;
import com.demo.modelschool.academic.ClassInfo;
import com.demo.modelschool.academic.FeeItemInfo;
import com.demo.modelschool.common.ApiException;
import com.demo.modelschool.common.PageResponse;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.FeeSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.InstalmentSummary;
import com.demo.modelschool.enrolment.internal.dto.PendingFeeSummaryResponse;
import com.demo.modelschool.enrolment.internal.dto.RecordInstalmentRequest;
import com.demo.modelschool.enrolment.internal.dto.UpdateFeeRequest;
import com.demo.modelschool.enrolment.internal.entity.StudentEnrolment;
import com.demo.modelschool.enrolment.internal.entity.StudentFee;
import com.demo.modelschool.enrolment.internal.entity.StudentFeeInstalment;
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
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FeeService {

    private final AcademicApi academicApi;
    private final StudentApi studentApi;
    private final StudentEnrolmentRepository studentEnrolmentRepository;
    private final StudentActivityRepository studentActivityRepository;
    private final StudentScholarshipRepository studentScholarshipRepository;
    private final StudentFeeRepository studentFeeRepository;
    private final StudentFeeInstalmentRepository studentFeeInstalmentRepository;

    @Transactional(readOnly = true)
    public FeeSummary getFee(Integer studentId, String academicYear) {
        String year = academicYear.trim();
        StudentEnrolment enrolment = requireEnrolment(studentId, year);
        StudentFee fee = studentFeeRepository.findByStudentIdAndAcademicYear(studentId, year)
                .orElseThrow(() -> ApiException.notFound("FEE_NOT_FOUND",
                        "Fee ledger not found for studentId=" + studentId + " and academicYear='" + year + "'."));

        List<StudentFeeInstalment> instalments = studentFeeInstalmentRepository
                .findByStudentFeeIdOrderByInstalmentNoAsc(fee.getId());
        return buildFeeSummary(enrolment, fee, instalments);
    }

    @Transactional
    public FeeSummary updateFee(Integer studentId, String academicYear, UpdateFeeRequest request) {
        String year = academicYear.trim();
        StudentEnrolment enrolment = requireEnrolment(studentId, year);
        StudentFee fee = studentFeeRepository.findForUpdate(studentId, year)
                .orElseThrow(() -> ApiException.notFound("FEE_NOT_FOUND",
                        "Fee ledger not found for studentId=" + studentId + " and academicYear='" + year + "'."));

        FeeBreakdown breakdown = computeBreakdown(enrolment);
        boolean manualOverride = request.totalFees() != null;
        BigDecimal newTotal;
        String defaultNote;

        if (manualOverride) {
            newTotal = request.totalFees();
            if (breakdown.standardFee() != null) {
                BigDecimal calculated = breakdown.calculatedTotal();
                defaultNote = newTotal.compareTo(calculated) != 0
                        ? "Manual fee override (calculated: " + calculated.toPlainString() + ")"
                        : "Fee updated";
            } else {
                defaultNote = "Manual fee override";
            }
        } else {
            if (breakdown.standardFee() == null) {
                throw ApiException.unprocessable("FEE_STRUCTURE_NOT_FOUND",
                        "No standard fee structure configured for standardId=" + enrolment.getStandardId()
                                + " and academicYear='" + year + "'.");
            }
            newTotal = breakdown.calculatedTotal();
            if (newTotal.compareTo(BigDecimal.ZERO) < 0) {
                throw ApiException.unprocessable("INVALID_FEE_TOTAL",
                        "Calculated total fees (" + newTotal + ") cannot be negative.");
            }
            defaultNote = "Fee recalculated";
        }

        List<StudentFeeInstalment> instalments = studentFeeInstalmentRepository
                .findByStudentFeeIdOrderByInstalmentNoAsc(fee.getId());
        BigDecimal totalPaid = instalments.stream()
                .map(StudentFeeInstalment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (newTotal.compareTo(totalPaid) < 0) {
            throw ApiException.unprocessable("FEE_BELOW_PAID_AMOUNT",
                    "New total fees (" + newTotal + ") is below already paid amount (" + totalPaid + ").");
        }

        fee.setTotalFees(newTotal);
        if (newTotal.compareTo(totalPaid) == 0) {
            fee.setNextInstalmentOn(null);
        } else if (request.nextInstalmentOn() != null) {
            fee.setNextInstalmentOn(request.nextInstalmentOn());
        }

        String callerRemark = trimToNull(request.remarks());
        String note = callerRemark != null
                ? (manualOverride && defaultNote.startsWith("Manual fee override (")
                        ? callerRemark + " | " + defaultNote
                        : callerRemark)
                : defaultNote;
        appendRemark(fee, note);
        fee = studentFeeRepository.saveAndFlush(fee);

        return toFeeSummary(fee, breakdown, instalments);
    }

    @Transactional
    public FeeSummary recordInstalment(Integer studentId, String academicYear, RecordInstalmentRequest request) {
        String year = academicYear.trim();
        StudentEnrolment enrolment = requireEnrolment(studentId, year);
        StudentFee fee = studentFeeRepository.findForUpdate(studentId, year)
                .orElseThrow(() -> ApiException.notFound("FEE_NOT_FOUND",
                        "Fee ledger not found for studentId=" + studentId + " and academicYear='" + year + "'."));

        List<StudentFeeInstalment> existing = studentFeeInstalmentRepository
                .findByStudentFeeIdOrderByInstalmentNoAsc(fee.getId());
        BigDecimal alreadyPaid = existing.stream()
                .map(StudentFeeInstalment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal currentDue = fee.getTotalFees().subtract(alreadyPaid);

        if (currentDue.compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.unprocessable("FEE_ALREADY_CLEARED",
                    "Fee ledger for studentId=" + studentId + " in '" + year + "' is already cleared.");
        }

        BigDecimal payment = request.amountPaid();
        if (payment.compareTo(currentDue) > 0) {
            throw ApiException.unprocessable("OVERPAYMENT",
                    "Payment amount (" + payment + ") exceeds remaining due amount (" + currentDue + ").");
        }

        int nextNo = studentFeeInstalmentRepository.findMaxInstalmentNo(fee.getId()) + 1;
        StudentFeeInstalment instalment = new StudentFeeInstalment();
        instalment.setStudentFee(fee);
        instalment.setInstalmentNo(nextNo);
        instalment.setAmountPaid(payment);
        instalment = studentFeeInstalmentRepository.saveAndFlush(instalment);

        BigDecimal newDue = currentDue.subtract(payment);
        if (newDue.compareTo(BigDecimal.ZERO) <= 0) {
            fee.setNextInstalmentOn(null);
        } else if (request.nextInstalmentOn() != null) {
            fee.setNextInstalmentOn(request.nextInstalmentOn());
        }
        String remark = trimToNull(request.remarks());
        if (remark != null) {
            appendRemark(fee, "Instalment #" + nextNo + ": " + remark);
        }
        fee = studentFeeRepository.saveAndFlush(fee);

        List<StudentFeeInstalment> allInstalments = new java.util.ArrayList<>(existing);
        allInstalments.add(instalment);
        return buildFeeSummary(enrolment, fee, allInstalments);
    }

    @Transactional(readOnly = true)
    public PageResponse<PendingFeeSummaryResponse> searchPendingFees(
            String academicYear,
            boolean overdueOnly,
            Pageable pageable
    ) {
        String normalizedYear = trimToNull(academicYear);
        LocalDate today = LocalDate.now();
        Page<StudentFee> page = studentFeeRepository.findPendingFees(normalizedYear, overdueOnly, today, pageable);

        if (page.isEmpty()) {
            return PageResponse.from(page.map(f -> null));
        }

        List<StudentFee> fees = page.getContent();
        Set<Integer> studentIds = fees.stream().map(StudentFee::getStudentId).collect(Collectors.toSet());
        Set<String> years = fees.stream().map(StudentFee::getAcademicYear).collect(Collectors.toSet());

        Map<Integer, StudentInfo> studentsById = studentApi.findStudentsByIds(studentIds);
        Map<StudentYearKey, StudentEnrolment> enrolmentsByKey = studentEnrolmentRepository
                .findByIdStudentIdIn(studentIds).stream()
                .collect(Collectors.toMap(
                        e -> new StudentYearKey(e.getId().getStudentId(), e.getId().getAcademicYear()),
                        e -> e
                ));
        Map<ClassKey, ClassInfo> classesByKey = academicApi.findClassesByAcademicYears(years).stream()
                .collect(Collectors.toMap(
                        c -> new ClassKey(c.academicYear(), c.standardId(), c.section()),
                        c -> c
                ));
        Map<Integer, List<StudentFeeInstalment>> instalmentsByFeeId = studentFeeInstalmentRepository
                .findByStudentFeeIdInOrderByInstalmentNoAsc(fees.stream().map(StudentFee::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(i -> i.getStudentFee().getId()));

        Page<PendingFeeSummaryResponse> mapped = page.map(fee -> {
            StudentInfo s = studentsById.get(fee.getStudentId());
            StudentEnrolment e = enrolmentsByKey.get(new StudentYearKey(fee.getStudentId(), fee.getAcademicYear()));
            ClassInfo c = e == null ? null : classesByKey.get(
                    new ClassKey(fee.getAcademicYear(), e.getStandardId(), e.getSection()));

            BigDecimal totalPaid = instalmentsByFeeId.getOrDefault(fee.getId(), List.of()).stream()
                    .map(StudentFeeInstalment::getAmountPaid)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal due = fee.getTotalFees().subtract(totalPaid);
            String status = totalPaid.compareTo(BigDecimal.ZERO) > 0 ? "PARTIALLY_PAID" : "UNPAID";
            boolean overdue = fee.getNextInstalmentOn() != null && fee.getNextInstalmentOn().isBefore(today);

            return new PendingFeeSummaryResponse(
                    fee.getId(),
                    fee.getStudentId(),
                    s != null ? s.firstName() : null,
                    s != null ? s.middleName() : null,
                    s != null ? s.lastName() : null,
                    s != null ? s.email() : null,
                    s != null ? s.phoneNumber() : null,
                    fee.getAcademicYear(),
                    e != null ? e.getStandardId() : null,
                    c != null ? c.standardName() : null,
                    e != null ? e.getSection() : null,
                    fee.getTotalFees(),
                    totalPaid,
                    due,
                    status,
                    fee.getNextInstalmentOn(),
                    overdue
            );
        });

        return PageResponse.from(mapped);
    }

    private StudentEnrolment requireEnrolment(Integer studentId, String academicYear) {
        return studentEnrolmentRepository.findByIdStudentIdAndIdAcademicYear(studentId, academicYear)
                .orElseThrow(() -> ApiException.notFound("ENROLMENT_NOT_FOUND",
                        "Enrolment not found for studentId=" + studentId + " and academicYear='" + academicYear + "'."));
    }

    private FeeBreakdown computeBreakdown(StudentEnrolment enrolment) {
        Integer studentId = enrolment.getId().getStudentId();
        String year = enrolment.getId().getAcademicYear();

        BigDecimal stdFee = academicApi.findStandardFee(enrolment.getStandardId(), year).orElse(null);
        List<Integer> actIds = studentActivityRepository.findByIdStudentIdAndAcademicYear(studentId, year)
                .stream().map(sa -> sa.getId().getActivityId()).toList();
        BigDecimal activitiesTotal = academicApi.findActivitiesByIds(actIds).values().stream()
                .map(FeeItemInfo::amount).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Integer> schIds = studentScholarshipRepository.findByIdStudentIdAndAcademicYear(studentId, year)
                .stream().map(ss -> ss.getId().getScholarshipId()).toList();
        BigDecimal scholarshipsTotal = academicApi.findScholarshipsByIds(schIds).values().stream()
                .map(FeeItemInfo::amount).reduce(BigDecimal.ZERO, BigDecimal::add);

        return new FeeBreakdown(stdFee, activitiesTotal, scholarshipsTotal);
    }

    private FeeSummary buildFeeSummary(
            StudentEnrolment enrolment,
            StudentFee fee,
            List<StudentFeeInstalment> instalments
    ) {
        return toFeeSummary(fee, computeBreakdown(enrolment), instalments);
    }

    private FeeSummary toFeeSummary(
            StudentFee fee,
            FeeBreakdown breakdown,
            List<StudentFeeInstalment> instalments
    ) {
        boolean manualOverride = breakdown.standardFee() != null
                && fee.getTotalFees().compareTo(breakdown.calculatedTotal()) != 0;

        List<InstalmentSummary> instalmentSummaries = instalments.stream()
                .map(i -> new InstalmentSummary(i.getInstalmentNo(), i.getAmountPaid()))
                .toList();
        BigDecimal totalPaid = instalmentSummaries.stream()
                .map(InstalmentSummary::amountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal dueAmount = fee.getTotalFees().subtract(totalPaid);
        boolean isCleared = dueAmount.compareTo(BigDecimal.ZERO) <= 0;

        return new FeeSummary(
                fee.getId(),
                fee.getAcademicYear(),
                breakdown.standardFee(),
                breakdown.activitiesTotal(),
                breakdown.scholarshipsTotal(),
                fee.getTotalFees(),
                manualOverride,
                totalPaid,
                dueAmount,
                isCleared,
                fee.getNextInstalmentOn(),
                fee.getRemarks(),
                instalmentSummaries
        );
    }

    private void appendRemark(StudentFee fee, String note) {
        String combined = fee.getRemarks() == null ? note : fee.getRemarks() + " | " + note;
        fee.setRemarks(combined.length() > 500 ? combined.substring(0, 500) : combined);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record FeeBreakdown(BigDecimal standardFee, BigDecimal activitiesTotal, BigDecimal scholarshipsTotal) {
        BigDecimal calculatedTotal() {
            return (standardFee == null ? BigDecimal.ZERO : standardFee)
                    .add(activitiesTotal)
                    .subtract(scholarshipsTotal);
        }
    }

    private record StudentYearKey(Integer studentId, String academicYear) {}

    private record ClassKey(String academicYear, Integer standardId, String section) {}
}

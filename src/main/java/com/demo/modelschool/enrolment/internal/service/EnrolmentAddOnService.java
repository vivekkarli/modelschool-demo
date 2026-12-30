package com.demo.modelschool.enrolment.internal.service;

import com.demo.modelschool.academic.AcademicApi;
import com.demo.modelschool.academic.FeeItemInfo;
import com.demo.modelschool.common.ApiException;
import com.demo.modelschool.enrolment.internal.dto.AddActivitiesRequest;
import com.demo.modelschool.enrolment.internal.dto.AddScholarshipsRequest;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse;
import com.demo.modelschool.enrolment.internal.entity.StudentActivity;
import com.demo.modelschool.enrolment.internal.entity.StudentActivityId;
import com.demo.modelschool.enrolment.internal.entity.StudentEnrolment;
import com.demo.modelschool.enrolment.internal.entity.StudentFee;
import com.demo.modelschool.enrolment.internal.entity.StudentFeeInstalment;
import com.demo.modelschool.enrolment.internal.entity.StudentScholarship;
import com.demo.modelschool.enrolment.internal.entity.StudentScholarshipId;
import com.demo.modelschool.enrolment.internal.repository.StudentActivityRepository;
import com.demo.modelschool.enrolment.internal.repository.StudentEnrolmentRepository;
import com.demo.modelschool.enrolment.internal.repository.StudentFeeInstalmentRepository;
import com.demo.modelschool.enrolment.internal.repository.StudentFeeRepository;
import com.demo.modelschool.enrolment.internal.repository.StudentScholarshipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EnrolmentAddOnService {

    private final AcademicApi academicApi;
    private final StudentEnrolmentRepository studentEnrolmentRepository;
    private final StudentActivityRepository studentActivityRepository;
    private final StudentScholarshipRepository studentScholarshipRepository;
    private final StudentFeeRepository studentFeeRepository;
    private final StudentFeeInstalmentRepository studentFeeInstalmentRepository;
    private final EnrolmentQueryService enrolmentQueryService;

    @Transactional
    public EnrolmentResponse addActivities(Integer studentId, String academicYear, AddActivitiesRequest request) {
        String year = academicYear.trim();
        StudentEnrolment enrolment = requireEnrolment(studentId, year);

        Set<Integer> uniqueIds = new LinkedHashSet<>(request.activityIds());
        List<FeeItemInfo> toAdd = new ArrayList<>(uniqueIds.size());
        BigDecimal addedAmount = BigDecimal.ZERO;
        for (Integer activityId : uniqueIds) {
            FeeItemInfo activity = academicApi.getActivityForAcademicYear(activityId, year);
            StudentActivityId linkId = new StudentActivityId(studentId, activityId);
            if (studentActivityRepository.existsById(linkId)) {
                throw ApiException.conflict("ACTIVITY_ALREADY_ENROLLED",
                        "Activity id=" + activityId + " is already added for student id=" + studentId + ".");
            }
            toAdd.add(activity);
            addedAmount = addedAmount.add(activity.amount());
        }

        StudentFee updatedFee = Boolean.TRUE.equals(request.recalculateFee())
                ? validateAndPrepareFee(enrolment, addedAmount, BigDecimal.ZERO, "Fee recalculated after adding activities")
                : null;

        for (FeeItemInfo activity : toAdd) {
            studentActivityRepository.save(new StudentActivity(new StudentActivityId(studentId, activity.id()), year));
        }
        studentActivityRepository.flush();
        if (updatedFee != null) {
            studentFeeRepository.saveAndFlush(updatedFee);
        }

        return enrolmentQueryService.getSingleEnrolment(studentId, year);
    }

    @Transactional
    public void removeActivity(Integer studentId, String academicYear, Integer activityId, boolean recalculateFee) {
        String year = academicYear.trim();
        StudentEnrolment enrolment = requireEnrolment(studentId, year);

        StudentActivityId linkId = new StudentActivityId(studentId, activityId);
        StudentActivity link = studentActivityRepository.findById(linkId)
                .filter(sa -> year.equals(sa.getAcademicYear()))
                .orElseThrow(() -> ApiException.notFound("ACTIVITY_NOT_ENROLLED",
                        "Activity id=" + activityId + " is not enrolled for student id=" + studentId
                                + " in academic year '" + year + "'."));

        FeeItemInfo activity = academicApi.getActivityForAcademicYear(activityId, year);

        StudentFee updatedFee = recalculateFee
                ? validateAndPrepareFee(enrolment, activity.amount().negate(), BigDecimal.ZERO,
                        "Fee recalculated after removing activity id=" + activityId)
                : null;

        studentActivityRepository.delete(link);
        studentActivityRepository.flush();
        if (updatedFee != null) {
            studentFeeRepository.saveAndFlush(updatedFee);
        }
    }

    @Transactional
    public EnrolmentResponse addScholarships(Integer studentId, String academicYear, AddScholarshipsRequest request) {
        String year = academicYear.trim();
        StudentEnrolment enrolment = requireEnrolment(studentId, year);

        Set<Integer> uniqueIds = new LinkedHashSet<>(request.scholarshipIds());
        List<FeeItemInfo> toAdd = new ArrayList<>(uniqueIds.size());
        BigDecimal addedDiscount = BigDecimal.ZERO;
        for (Integer scholarshipId : uniqueIds) {
            FeeItemInfo scholarship = academicApi.getScholarshipForAcademicYear(scholarshipId, year);
            StudentScholarshipId linkId = new StudentScholarshipId(studentId, scholarshipId);
            if (studentScholarshipRepository.existsById(linkId)) {
                throw ApiException.conflict("SCHOLARSHIP_ALREADY_AWARDED",
                        "Scholarship id=" + scholarshipId + " is already awarded to student id=" + studentId + ".");
            }
            toAdd.add(scholarship);
            addedDiscount = addedDiscount.add(scholarship.amount());
        }

        StudentFee updatedFee = Boolean.TRUE.equals(request.recalculateFee())
                ? validateAndPrepareFee(enrolment, BigDecimal.ZERO, addedDiscount,
                        "Fee recalculated after awarding scholarships")
                : null;

        for (FeeItemInfo scholarship : toAdd) {
            studentScholarshipRepository.save(new StudentScholarship(
                    new StudentScholarshipId(studentId, scholarship.id()), year));
        }
        studentScholarshipRepository.flush();
        if (updatedFee != null) {
            studentFeeRepository.saveAndFlush(updatedFee);
        }

        return enrolmentQueryService.getSingleEnrolment(studentId, year);
    }

    @Transactional
    public void removeScholarship(Integer studentId, String academicYear, Integer scholarshipId, boolean recalculateFee) {
        String year = academicYear.trim();
        StudentEnrolment enrolment = requireEnrolment(studentId, year);

        StudentScholarshipId linkId = new StudentScholarshipId(studentId, scholarshipId);
        StudentScholarship link = studentScholarshipRepository.findById(linkId)
                .filter(ss -> year.equals(ss.getAcademicYear()))
                .orElseThrow(() -> ApiException.notFound("SCHOLARSHIP_NOT_AWARDED",
                        "Scholarship id=" + scholarshipId + " is not awarded to student id=" + studentId
                                + " in academic year '" + year + "'."));

        FeeItemInfo scholarship = academicApi.getScholarshipForAcademicYear(scholarshipId, year);

        StudentFee updatedFee = recalculateFee
                ? validateAndPrepareFee(enrolment, BigDecimal.ZERO, scholarship.amount().negate(),
                        "Fee recalculated after revoking scholarship id=" + scholarshipId)
                : null;

        studentScholarshipRepository.delete(link);
        studentScholarshipRepository.flush();
        if (updatedFee != null) {
            studentFeeRepository.saveAndFlush(updatedFee);
        }
    }

    private StudentEnrolment requireEnrolment(Integer studentId, String academicYear) {
        return studentEnrolmentRepository.findByIdStudentIdAndIdAcademicYear(studentId, academicYear)
                .orElseThrow(() -> ApiException.notFound("ENROLMENT_NOT_FOUND",
                        "Enrolment not found for studentId=" + studentId + " and academicYear='" + academicYear + "'."));
    }

    private StudentFee validateAndPrepareFee(
            StudentEnrolment enrolment,
            BigDecimal activityDelta,
            BigDecimal scholarshipDelta,
            String reason
    ) {
        Integer studentId = enrolment.getId().getStudentId();
        String year = enrolment.getId().getAcademicYear();

        StudentFee fee = studentFeeRepository.findByStudentIdAndAcademicYear(studentId, year).orElse(null);
        if (fee == null) {
            return null;
        }

        BigDecimal stdFee = academicApi.findStandardFee(enrolment.getStandardId(), year)
                .orElseThrow(() -> ApiException.unprocessable("FEE_STRUCTURE_NOT_FOUND",
                        "No standard fee structure configured for standardId=" + enrolment.getStandardId()
                                + " and academicYear='" + year + "'."));

        List<Integer> actIds = studentActivityRepository.findByIdStudentIdAndAcademicYear(studentId, year)
                .stream().map(sa -> sa.getId().getActivityId()).toList();
        BigDecimal activitiesTotal = academicApi.findActivitiesByIds(actIds).values().stream()
                .map(FeeItemInfo::amount).reduce(BigDecimal.ZERO, BigDecimal::add)
                .add(activityDelta);

        List<Integer> schIds = studentScholarshipRepository.findByIdStudentIdAndAcademicYear(studentId, year)
                .stream().map(ss -> ss.getId().getScholarshipId()).toList();
        BigDecimal scholarshipsTotal = academicApi.findScholarshipsByIds(schIds).values().stream()
                .map(FeeItemInfo::amount).reduce(BigDecimal.ZERO, BigDecimal::add)
                .add(scholarshipDelta);

        BigDecimal newTotal = stdFee.add(activitiesTotal).subtract(scholarshipsTotal);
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
        String combined = fee.getRemarks() == null ? reason : fee.getRemarks() + " | " + reason;
        fee.setRemarks(combined.length() > 500 ? combined.substring(0, 500) : combined);
        return fee;
    }
}

package com.demo.modelschool.enrolment.internal.dto;

import com.demo.modelschool.enrolment.internal.entity.*;
import com.demo.modelschool.enrolment.internal.repository.*;
import com.demo.modelschool.enrolment.internal.dto.*;
import com.demo.modelschool.enrolment.internal.service.*;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "Response payload returned after enrolling a student.")
public record EnrolmentResponse(
        Integer studentId,
        String firstName,
        String middleName,
        String lastName,
        String email,
        String phoneNumber,
        ClassSummary studentClass,
        List<GuardianSummary> guardians,
        List<ActivitySummary> activities,
        List<ScholarshipSummary> scholarships,
        FeeSummary feeDetails,
        ReadinessSummary readiness
) {
    public record ClassSummary(
            Integer id,
            String academicYear,
            Integer standardId,
            String standardName,
            String section
    ) {}

    public record GuardianSummary(
            Integer id,
            String name,
            String email,
            String phoneNumber,
            String relationshipName
    ) {}

    public record ActivitySummary(
            Integer id,
            String name,
            BigDecimal amount
    ) {}

    public record ScholarshipSummary(
            Integer id,
            String name,
            BigDecimal amount
    ) {}

    public record FeeSummary(
            Integer studentFeeId,
            String academicYear,
            BigDecimal standardFeeAmount,
            BigDecimal activitiesTotal,
            BigDecimal scholarshipsTotal,
            BigDecimal totalFees,
            boolean manualFeeOverride,
            BigDecimal totalPaid,
            BigDecimal dueAmount,
            boolean isCleared,
            LocalDate nextInstalmentOn,
            String remarks,
            List<InstalmentSummary> instalments
    ) {}

    public record InstalmentSummary(
            Integer instalmentNo,
            BigDecimal amountPaid
    ) {}

    public record ReadinessSummary(
            boolean hasGuardian,
            String feeStatus,
            List<String> pendingSteps
    ) {}
}

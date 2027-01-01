package com.demo.modelschool.enrolment.internal.dto;

import com.demo.modelschool.enrolment.internal.entity.*;
import com.demo.modelschool.enrolment.internal.repository.*;
import com.demo.modelschool.enrolment.internal.dto.*;
import com.demo.modelschool.enrolment.internal.service.*;

import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.ActivitySummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.ClassSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.FeeSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.GuardianSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.ReadinessSummary;
import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.ScholarshipSummary;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Consolidated student profile with multi-year enrolment history.")
public record StudentEnrolmentsResponse(
        Integer studentId,
        String firstName,
        String middleName,
        String lastName,
        String email,
        String phoneNumber,
        List<GuardianSummary> guardians,
        List<YearlyEnrolmentView> enrolments
) {
    public record YearlyEnrolmentView(
            String academicYear,
            ClassSummary studentClass,
            List<ActivitySummary> activities,
            List<ScholarshipSummary> scholarships,
            FeeSummary feeDetails,
            ReadinessSummary readiness
    ) {}
}

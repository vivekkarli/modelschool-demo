package com.demo.modelschool.enrolment.internal.dto;

import com.demo.modelschool.enrolment.internal.entity.*;
import com.demo.modelschool.enrolment.internal.repository.*;
import com.demo.modelschool.enrolment.internal.dto.*;
import com.demo.modelschool.enrolment.internal.service.*;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Flat enrolment row for the Principal dashboard list.")
public record EnrolmentSummaryResponse(
        Integer studentId,
        String firstName,
        String middleName,
        String lastName,
        String email,
        String phoneNumber,
        String academicYear,
        Integer standardId,
        String standardName,
        String section,
        BigDecimal totalFees,
        BigDecimal totalPaid,
        BigDecimal dueAmount,
        boolean hasGuardian,
        String feeStatus,
        List<String> pendingSteps
) {}

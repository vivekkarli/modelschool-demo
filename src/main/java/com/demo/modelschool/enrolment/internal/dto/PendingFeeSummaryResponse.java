package com.demo.modelschool.enrolment.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Summary row for the pending / overdue fees report.")
public record PendingFeeSummaryResponse(
        Integer studentFeeId,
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
        String feeStatus,
        LocalDate nextInstalmentOn,
        boolean overdue
) {}

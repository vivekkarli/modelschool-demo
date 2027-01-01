package com.demo.modelschool.enrolment.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Request to recalculate totalFees from current standard/activities/scholarships or apply a manual override.")
public record UpdateFeeRequest(
        @DecimalMin(value = "0.00", message = "totalFees must be >= 0")
        @Digits(integer = 10, fraction = 2, message = "totalFees must have at most 10 integer digits and 2 decimal places")
        @Schema(description = "Manual override total. If omitted, totalFees is recalculated from standard fee + activities - scholarships.", example = "25000.00")
        BigDecimal totalFees,

        @FutureOrPresent(message = "nextInstalmentOn cannot be in the past")
        @Schema(description = "Optional updated next instalment due date (cleared automatically if fee is paid in full).", example = "2027-02-15")
        LocalDate nextInstalmentOn,

        @Size(max = 500, message = "remarks must not exceed 500 characters")
        @Schema(example = "Revised after scholarship review")
        String remarks
) {}

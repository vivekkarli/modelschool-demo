package com.demo.modelschool.enrolment.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Request to record a fee instalment payment.")
public record RecordInstalmentRequest(
        @NotNull(message = "amountPaid is required")
        @DecimalMin(value = "0.01", message = "amountPaid must be > 0")
        @Digits(integer = 10, fraction = 2, message = "amountPaid must have at most 10 integer digits and 2 decimal places")
        @Schema(example = "10000.00")
        BigDecimal amountPaid,

        @FutureOrPresent(message = "nextInstalmentOn cannot be in the past")
        @Schema(description = "Optional next due date if balance remains; ignored/cleared when paid in full.", example = "2027-02-15")
        LocalDate nextInstalmentOn,

        @Size(max = 500, message = "remarks must not exceed 500 characters")
        @Schema(example = "Second instalment via UPI")
        String remarks
) {}

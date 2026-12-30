package com.demo.modelschool.enrolment.internal.dto;

import com.demo.modelschool.enrolment.internal.entity.*;
import com.demo.modelschool.enrolment.internal.repository.*;
import com.demo.modelschool.enrolment.internal.dto.*;
import com.demo.modelschool.enrolment.internal.service.*;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Request payload to transfer a student to a different standard and/or section within the same academic year.")
public record TransferEnrolmentRequest(
        @NotNull(message = "standardId is required")
        @Positive(message = "standardId must be positive")
        @Schema(example = "2")
        Integer standardId,

        @NotBlank(message = "section is required")
        @Size(max = 10, message = "section must not exceed 10 characters")
        @Schema(example = "B")
        String section,

        @Schema(description = "When true and standardId changes, recalculates student_fee.total_fees from the new standard fee + activities - scholarships. Defaults to false to protect manual overrides.", example = "false")
        Boolean recalculateFee,

        @Size(max = 500, message = "remarks must not exceed 500 characters")
        @Schema(example = "Transferred to section B on parent request")
        String remarks
) {}

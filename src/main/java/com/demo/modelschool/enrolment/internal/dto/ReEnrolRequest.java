package com.demo.modelschool.enrolment.internal.dto;

import com.demo.modelschool.enrolment.internal.dto.EnrolmentRequest.FeeRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Request payload to re-enrol / promote an existing student into a new academic year.")
public record ReEnrolRequest(
        @NotBlank(message = "academicYear is required")
        @Pattern(regexp = "^[0-9]{4}-[0-9]{2}$", message = "academicYear must match YYYY-YY")
        @Schema(example = "2026-27")
        String academicYear,

        @NotNull(message = "standardId is required")
        @Positive(message = "standardId must be positive")
        @Schema(example = "2")
        Integer standardId,

        @NotBlank(message = "section is required")
        @Size(max = 10, message = "section must not exceed 10 characters")
        @Schema(example = "B")
        String section,

        @Schema(description = "Optional activity IDs for the target academic year.", example = "[1, 2]")
        List<@NotNull(message = "activityId must not be null") @Positive(message = "activityId must be positive") Integer> activityIds,

        @Schema(description = "Optional scholarship IDs for the target academic year.", example = "[1]")
        List<@NotNull(message = "scholarshipId must not be null") @Positive(message = "scholarshipId must be positive") Integer> scholarshipIds,

        @Valid
        @Schema(description = "Optional fee override, initial payment, next instalment date, and remarks.")
        FeeRequest fee
) {}

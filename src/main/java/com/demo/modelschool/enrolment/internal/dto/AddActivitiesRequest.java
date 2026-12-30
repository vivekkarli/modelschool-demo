package com.demo.modelschool.enrolment.internal.dto;

import com.demo.modelschool.enrolment.internal.entity.*;
import com.demo.modelschool.enrolment.internal.repository.*;
import com.demo.modelschool.enrolment.internal.dto.*;
import com.demo.modelschool.enrolment.internal.service.*;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

@Schema(description = "Request to add activities to an existing student enrolment.")
public record AddActivitiesRequest(
        @NotEmpty(message = "activityIds must not be empty")
        @Schema(example = "[1, 2]")
        List<@NotNull(message = "activityId must not be null") @Positive(message = "activityId must be positive") Integer> activityIds,

        @Schema(description = "When true, recalculates student_fee.total_fees from standard fee + activities - scholarships. Defaults to false to protect manual overrides.", example = "false")
        Boolean recalculateFee
) {}

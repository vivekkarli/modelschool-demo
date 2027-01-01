package com.demo.modelschool.academic.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Request payload to assign a class teacher (in-charge).")
public record AssignClassTeacherRequest(
        @NotNull(message = "teacherId is required")
        @Positive(message = "teacherId must be positive")
        @Schema(example = "1")
        Integer teacherId
) {}

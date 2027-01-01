package com.demo.modelschool.academic.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Request payload to assign a teacher to a subject in a class.")
public record AssignSubjectRequest(
        @NotNull(message = "studentClassId is required")
        @Positive(message = "studentClassId must be positive")
        @Schema(example = "1")
        Integer studentClassId,

        @NotNull(message = "subjectId is required")
        @Positive(message = "subjectId must be positive")
        @Schema(example = "1")
        Integer subjectId
) {}

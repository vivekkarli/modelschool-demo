package com.demo.modelschool.student.internal.dto;

import com.demo.modelschool.student.internal.entity.*;
import com.demo.modelschool.student.internal.repository.*;
import com.demo.modelschool.student.internal.dto.*;
import com.demo.modelschool.student.internal.service.*;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request to update a linked guardian's relationship.")
public record UpdateGuardianRelationshipRequest(
        @NotBlank(message = "relationshipName is required")
        @Size(max = 50, message = "relationshipName must not exceed 50 characters")
        @Schema(example = "GUARDIAN")
        String relationshipName
) {}

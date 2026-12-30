package com.demo.modelschool.student.internal.dto;

import com.demo.modelschool.student.internal.entity.*;
import com.demo.modelschool.student.internal.repository.*;
import com.demo.modelschool.student.internal.dto.*;
import com.demo.modelschool.student.internal.service.*;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Partial update payload for a student's basic profile.")
public record UpdateStudentRequest(
        @Size(max = 100, message = "firstName must not exceed 100 characters")
        @Schema(example = "Aarav")
        String firstName,

        @Size(max = 100, message = "middleName must not exceed 100 characters")
        @Schema(example = "Kumar")
        String middleName,

        @Size(max = 100, message = "lastName must not exceed 100 characters")
        @Schema(example = "Sharma")
        String lastName
) {}

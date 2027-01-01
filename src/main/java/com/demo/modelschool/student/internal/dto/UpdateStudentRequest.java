package com.demo.modelschool.student.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Partial update payload for a student's basic profile and contact details.")
public record UpdateStudentRequest(
        @Size(max = 100, message = "firstName must not exceed 100 characters")
        @Schema(example = "Aarav")
        String firstName,

        @Size(max = 100, message = "middleName must not exceed 100 characters")
        @Schema(example = "Kumar")
        String middleName,

        @Size(max = 100, message = "lastName must not exceed 100 characters")
        @Schema(example = "Sharma")
        String lastName,

        @Email(message = "email must be a valid email address")
        @Size(max = 150, message = "email must not exceed 150 characters")
        @Schema(example = "aarav.sharma@modelschool.edu")
        String email,

        @Pattern(regexp = "^[0-9+\\-\\s()]{7,20}$", message = "phoneNumber must be 7-20 valid phone characters")
        @Schema(example = "9845011122")
        String phoneNumber
) {}

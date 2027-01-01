package com.demo.modelschool.academic.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Request payload to pre-enrol a new teacher.")
public record CreateTeacherRequest(
        @Size(max = 50, message = "employeeId must not exceed 50 characters")
        @Schema(example = "EMP-006")
        String employeeId,

        @NotBlank(message = "firstName is required")
        @Size(max = 100, message = "firstName must not exceed 100 characters")
        @Schema(example = "Meena")
        String firstName,

        @Size(max = 100, message = "middleName must not exceed 100 characters")
        @Schema(example = "Rani")
        String middleName,

        @Size(max = 100, message = "lastName must not exceed 100 characters")
        @Schema(example = "Kulkarni")
        String lastName,

        @Email(message = "email must be a valid email address")
        @Size(max = 150, message = "email must not exceed 150 characters")
        @Schema(example = "meena.kulkarni@modelschool.edu")
        String email,

        @Pattern(regexp = "^[0-9+\\-\\s()]{7,20}$", message = "phoneNumber must be 7-20 valid phone characters")
        @Schema(example = "9845001006")
        String phoneNumber,

        @Size(max = 150, message = "qualification must not exceed 150 characters")
        @Schema(example = "M.Sc Biology, B.Ed")
        String qualification,

        @Schema(example = "2026-06-01")
        LocalDate joinedOn
) {}

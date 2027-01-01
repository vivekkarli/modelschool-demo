package com.demo.modelschool.account.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VerifyAccountRequest(
        @NotBlank(message = "userType is required")
        @Pattern(regexp = "^(STUDENT|TEACHER|GUARDIAN)$", message = "userType must be STUDENT, TEACHER, or GUARDIAN")
        String userType,

        @Size(max = 150, message = "email must not exceed 150 characters")
        String email,

        @Size(max = 20, message = "phoneNumber must not exceed 20 characters")
        String phoneNumber
) {}

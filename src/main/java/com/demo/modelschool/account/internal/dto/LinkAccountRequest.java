package com.demo.modelschool.account.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record LinkAccountRequest(
        @NotBlank(message = "userType is required")
        @Pattern(regexp = "^(STUDENT|TEACHER|GUARDIAN)$", message = "userType must be STUDENT, TEACHER, or GUARDIAN")
        String userType,

        @NotNull(message = "profileId is required")
        @Positive(message = "profileId must be positive")
        Integer profileId,

        @NotNull(message = "userId is required")
        @Positive(message = "userId must be positive")
        Integer userId
) {}

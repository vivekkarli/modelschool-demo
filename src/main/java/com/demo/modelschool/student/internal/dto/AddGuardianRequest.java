package com.demo.modelschool.student.internal.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Request to link an existing guardian or create and link a new guardian.")
public record AddGuardianRequest(
        @Positive(message = "guardianId must be positive")
        @Schema(description = "Existing guardian ID (mutually exclusive with newGuardian).", example = "1")
        Integer guardianId,

        @Valid
        @Schema(description = "New guardian details (mutually exclusive with guardianId).")
        NewGuardianDetails newGuardian,

        @NotBlank(message = "relationshipName is required")
        @Size(max = 50, message = "relationshipName must not exceed 50 characters")
        @Schema(example = "FATHER")
        String relationshipName
) {
    @JsonIgnore
    @Schema(hidden = true)
    @AssertTrue(message = "provide exactly one of guardianId or newGuardian")
    public boolean isGuardianReferenceValid() {
        return (guardianId != null) ^ (newGuardian != null);
    }

    public record NewGuardianDetails(
            @NotBlank(message = "name is required")
            @Size(max = 150, message = "name must not exceed 150 characters")
            @Schema(example = "Ramesh Sharma")
            String name,

            @Email(message = "email must be a valid email address")
            @Size(max = 150, message = "email must not exceed 150 characters")
            @Schema(example = "ramesh.sharma@example.com")
            String email,

            @NotBlank(message = "phoneNumber is required")
            @Pattern(regexp = "^[0-9+\\-\\s()]{7,20}$", message = "phoneNumber must be 7-20 valid phone characters")
            @Schema(example = "9845010001")
            String phoneNumber,

            @NotBlank(message = "addressLine1 is required")
            @Size(max = 255, message = "addressLine1 must not exceed 255 characters")
            @Schema(example = "12 MG Road")
            String addressLine1,

            @Size(max = 255, message = "addressLine2 must not exceed 255 characters")
            String addressLine2,

            @Size(max = 255, message = "addressLine3 must not exceed 255 characters")
            String addressLine3,

            @NotBlank(message = "district is required")
            @Size(max = 100, message = "district must not exceed 100 characters")
            @Schema(example = "Bengaluru Urban")
            String district,

            @NotBlank(message = "state is required")
            @Size(max = 100, message = "state must not exceed 100 characters")
            @Schema(example = "Karnataka")
            String state,

            @NotBlank(message = "pinCode is required")
            @Pattern(regexp = "^[0-9A-Za-z\\-\\s]{4,10}$", message = "pinCode must be 4-10 alphanumeric characters")
            @Schema(example = "560001")
            String pinCode
    ) {}
}

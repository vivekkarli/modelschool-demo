package com.demo.modelschool.enrolment.internal.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "Request payload to enrol a new student (quick or full enrolment).")
public record EnrolmentRequest(
        @Valid
        @NotNull(message = "student details are required")
        StudentDetailsRequest student,

        @Valid
        @NotNull(message = "enrolment details are required")
        ClassEnrolmentRequest enrolment,

        @Schema(description = "Optional guardians to link (existing guardianId or newGuardian details).")
        List<@Valid GuardianAssignmentRequest> guardians,

        @Schema(description = "Optional activity IDs for the enrolment academic year.", example = "[1, 2]")
        List<@NotNull(message = "activityId must not be null") @Positive(message = "activityId must be positive") Integer> activityIds,

        @Schema(description = "Optional scholarship IDs for the enrolment academic year.", example = "[1]")
        List<@NotNull(message = "scholarshipId must not be null") @Positive(message = "scholarshipId must be positive") Integer> scholarshipIds,

        @Valid
        @Schema(description = "Optional fee overrides, initial payment, due date, and remarks.")
        FeeRequest fee
) {
    public record StudentDetailsRequest(
            @NotBlank(message = "firstName is required")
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

    public record ClassEnrolmentRequest(
            @NotBlank(message = "academicYear is required")
            @Pattern(regexp = "^[0-9]{4}-[0-9]{2}$", message = "academicYear must match YYYY-YY")
            @Schema(example = "2026-27")
            String academicYear,

            @NotNull(message = "standardId is required")
            @Positive(message = "standardId must be positive")
            @Schema(example = "3")
            Integer standardId,

            @NotBlank(message = "section is required")
            @Size(max = 10, message = "section must not exceed 10 characters")
            @Schema(example = "A")
            String section
    ) {}

    public record GuardianAssignmentRequest(
            @Positive(message = "guardianId must be positive")
            @Schema(description = "Existing guardian ID (mutually exclusive with newGuardian).", example = "1")
            Integer guardianId,

            @Valid
            @Schema(description = "New guardian details (mutually exclusive with guardianId).")
            NewGuardianRequest newGuardian,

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
    }

    public record NewGuardianRequest(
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
            @Schema(example = "Block 1")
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

    public record FeeRequest(
            @DecimalMin(value = "0.00", message = "totalFees must be >= 0")
            @Digits(integer = 10, fraction = 2, message = "totalFees must have at most 10 integer digits and 2 decimal places")
            @Schema(description = "Optional manual override; if omitted, auto-calculated from standard fee + activities - scholarships.", example = "20000.00")
            BigDecimal totalFees,

            @DecimalMin(value = "0.01", message = "initialPayment must be > 0")
            @Digits(integer = 10, fraction = 2, message = "initialPayment must have at most 10 integer digits and 2 decimal places")
            @Schema(description = "Optional initial payment persisted as instalment #1.", example = "10000.00")
            BigDecimal initialPayment,

            @FutureOrPresent(message = "nextInstalmentOn cannot be in the past")
            @Schema(example = "2027-01-15")
            LocalDate nextInstalmentOn,

            @Size(max = 500, message = "remarks must not exceed 500 characters")
            @Schema(example = "Admission payment")
            String remarks
    ) {}
}

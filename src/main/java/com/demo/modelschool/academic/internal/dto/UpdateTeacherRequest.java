package com.demo.modelschool.academic.internal.dto;

import com.demo.modelschool.academic.internal.entity.TeacherStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Partial update payload for a teacher profile. Null fields are left unchanged.")
public record UpdateTeacherRequest(
        @Size(max = 50, message = "employeeId must not exceed 50 characters")
        String employeeId,

        @Size(max = 100, message = "firstName must not exceed 100 characters")
        String firstName,

        @Size(max = 100, message = "middleName must not exceed 100 characters")
        String middleName,

        @Size(max = 100, message = "lastName must not exceed 100 characters")
        String lastName,

        @Email(message = "email must be a valid email address")
        @Size(max = 150, message = "email must not exceed 150 characters")
        String email,

        @Pattern(regexp = "^[0-9+\\-\\s()]{7,20}$", message = "phoneNumber must be 7-20 valid phone characters")
        String phoneNumber,

        @Size(max = 150, message = "qualification must not exceed 150 characters")
        String qualification,

        LocalDate joinedOn,

        TeacherStatus status
) {}

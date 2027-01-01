package com.demo.modelschool.student.internal.dto;

import com.demo.modelschool.student.internal.entity.Student;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Basic student profile response.")
public record StudentProfileResponse(
        Integer id,
        String firstName,
        String middleName,
        String lastName,
        String email,
        String phoneNumber,
        String createdBy,
        LocalDateTime createdOn,
        String updatedBy,
        LocalDateTime updatedOn
) {
    public static StudentProfileResponse from(Student student) {
        return new StudentProfileResponse(
                student.getId(),
                student.getFirstName(),
                student.getMiddleName(),
                student.getLastName(),
                student.getEmail(),
                student.getPhoneNumber(),
                student.getCreatedBy(),
                student.getCreatedOn(),
                student.getUpdatedBy(),
                student.getUpdatedOn()
        );
    }
}

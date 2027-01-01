package com.demo.modelschool.academic.internal.dto;

import com.demo.modelschool.academic.internal.entity.Teacher;
import com.demo.modelschool.academic.internal.entity.TeacherStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "Full teacher profile response.")
public record TeacherResponse(
        Integer id,
        String employeeId,
        String firstName,
        String middleName,
        String lastName,
        String email,
        String phoneNumber,
        String qualification,
        LocalDate joinedOn,
        TeacherStatus status,
        Integer userId,
        boolean accountLinked,
        String createdBy,
        LocalDateTime createdOn,
        String updatedBy,
        LocalDateTime updatedOn
) {
    public static TeacherResponse from(Teacher teacher) {
        return new TeacherResponse(
                teacher.getId(),
                teacher.getEmployeeId(),
                teacher.getFirstName(),
                teacher.getMiddleName(),
                teacher.getLastName(),
                teacher.getEmail(),
                teacher.getPhoneNumber(),
                teacher.getQualification(),
                teacher.getJoinedOn(),
                teacher.getStatus(),
                teacher.getUserId(),
                teacher.getUserId() != null,
                teacher.getCreatedBy(),
                teacher.getCreatedOn(),
                teacher.getUpdatedBy(),
                teacher.getUpdatedOn()
        );
    }
}

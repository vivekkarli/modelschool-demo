package com.demo.modelschool.academic.internal.dto;

import com.demo.modelschool.academic.internal.entity.Teacher;
import com.demo.modelschool.academic.internal.entity.TeacherStatus;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Basic teacher summary including contact details.")
public record TeacherSummaryResponse(
        Integer id,
        String employeeId,
        String firstName,
        String middleName,
        String lastName,
        String email,
        String phoneNumber,
        TeacherStatus status
) {
    public static TeacherSummaryResponse from(Teacher teacher) {
        if (teacher == null) {
            return null;
        }
        return new TeacherSummaryResponse(
                teacher.getId(),
                teacher.getEmployeeId(),
                teacher.getFirstName(),
                teacher.getMiddleName(),
                teacher.getLastName(),
                teacher.getEmail(),
                teacher.getPhoneNumber(),
                teacher.getStatus()
        );
    }
}

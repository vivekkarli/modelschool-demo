package com.demo.modelschool.enrolment.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Roster of students enrolled in a class.")
public record ClassRosterResponse(
        Integer classId,
        String academicYear,
        Integer standardId,
        String standardName,
        String section,
        Integer capacity,
        int enrolledCount,
        List<RosterStudent> students
) {
    public record RosterStudent(
            Integer studentId,
            String firstName,
            String middleName,
            String lastName,
            String email,
            String phoneNumber
    ) {}
}

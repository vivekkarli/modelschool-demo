package com.demo.modelschool.academic.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Class teacher and subject teachers assigned to a class.")
public record ClassTeachersResponse(
        Integer classId,
        String academicYear,
        Integer standardId,
        String standardName,
        String section,
        TeacherSummaryResponse classTeacher,
        List<ClassSubjectTeacherSummary> subjectTeachers
) {
    public record ClassSubjectTeacherSummary(
            Integer assignmentId,
            Integer subjectId,
            String subjectName,
            TeacherSummaryResponse teacher
    ) {}
}

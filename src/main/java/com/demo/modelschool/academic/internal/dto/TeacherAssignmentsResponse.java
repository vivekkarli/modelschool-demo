package com.demo.modelschool.academic.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Class-teacher and subject allocations for a teacher.")
public record TeacherAssignmentsResponse(
        Integer teacherId,
        List<AssignedClassSummary> classTeacherOf,
        List<SubjectAllocationSummary> subjectAllocations
) {
    public record AssignedClassSummary(
            Integer classId,
            String academicYear,
            Integer standardId,
            String standardName,
            String section
    ) {}

    public record SubjectAllocationSummary(
            Integer assignmentId,
            Integer classId,
            String academicYear,
            Integer standardId,
            String standardName,
            String section,
            Integer subjectId,
            String subjectName
    ) {}
}

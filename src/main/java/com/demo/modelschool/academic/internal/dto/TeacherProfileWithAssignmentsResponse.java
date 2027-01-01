package com.demo.modelschool.academic.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Self-service profile and assignments for the authenticated teacher.")
public record TeacherProfileWithAssignmentsResponse(
        TeacherResponse profile,
        TeacherAssignmentsResponse assignments
) {}

package com.demo.modelschool.academic.internal.controller;

import com.demo.modelschool.academic.internal.dto.AssignClassTeacherRequest;
import com.demo.modelschool.academic.internal.dto.ClassTeachersResponse;
import com.demo.modelschool.academic.internal.service.TeacherAssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/classes/{classId}")
@RequiredArgsConstructor
@Tag(name = "Class Teachers", description = "Class teacher (in-charge) and subject teacher views for a class")
public class ClassTeacherController {

    private final TeacherAssignmentService teacherAssignmentService;

    @PutMapping(value = "/class-teacher", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Assign or replace the class teacher (in-charge)")
    public ClassTeachersResponse assignClassTeacher(
            @PathVariable Integer classId,
            @Valid @RequestBody AssignClassTeacherRequest request
    ) {
        return teacherAssignmentService.assignClassTeacher(classId, request);
    }

    @DeleteMapping("/class-teacher")
    @Operation(summary = "Remove the class teacher from a class")
    public ResponseEntity<Void> removeClassTeacher(@PathVariable Integer classId) {
        teacherAssignmentService.removeClassTeacher(classId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/teachers", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "List class teacher and subject teachers for a class")
    public ClassTeachersResponse getClassTeachers(@PathVariable Integer classId) {
        return teacherAssignmentService.getClassTeachers(classId);
    }
}

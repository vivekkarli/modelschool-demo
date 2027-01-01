package com.demo.modelschool.academic.internal.controller;

import com.demo.modelschool.academic.internal.dto.AssignSubjectRequest;
import com.demo.modelschool.academic.internal.dto.CreateTeacherRequest;
import com.demo.modelschool.academic.internal.dto.TeacherAssignmentsResponse;
import com.demo.modelschool.academic.internal.dto.TeacherAssignmentsResponse.SubjectAllocationSummary;
import com.demo.modelschool.academic.internal.dto.TeacherProfileWithAssignmentsResponse;
import com.demo.modelschool.academic.internal.dto.TeacherResponse;
import com.demo.modelschool.academic.internal.dto.UpdateTeacherRequest;
import com.demo.modelschool.academic.internal.entity.TeacherStatus;
import com.demo.modelschool.academic.internal.service.TeacherAssignmentService;
import com.demo.modelschool.academic.internal.service.TeacherService;
import com.demo.modelschool.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/teachers")
@RequiredArgsConstructor
@Tag(name = "Teachers", description = "Teacher onboarding, directory, self-service profile, and subject assignments")
public class TeacherController {

    private final TeacherService teacherService;
    private final TeacherAssignmentService teacherAssignmentService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Create / pre-enrol a teacher")
    public ResponseEntity<TeacherResponse> create(@Valid @RequestBody CreateTeacherRequest request) {
        TeacherResponse created = teacherService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Search teachers", description = "Excludes INACTIVE teachers by default unless status or includeInactive=true is supplied.")
    public PageResponse<TeacherResponse> search(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) TeacherStatus status,
            @RequestParam(defaultValue = "false") boolean includeInactive,
            @RequestParam(required = false) Boolean accountLinked,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by("id").ascending()
        );
        return teacherService.search(query, status, includeInactive, accountLinked, pageable);
    }

    @GetMapping(value = "/me", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get authenticated teacher profile and assignments", description = "Resolves the teacher profile from JWT claim 'uid' -> teacher.user_id.")
    public TeacherProfileWithAssignmentsResponse getMe(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String academicYear
    ) {
        Integer uid = null;
        if (jwt != null && jwt.getClaim("uid") instanceof Number n) {
            uid = n.intValue();
        }
        return teacherService.getMyProfile(uid, academicYear);
    }

    @GetMapping(value = "/{teacherId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get teacher profile by ID")
    public TeacherResponse getById(@PathVariable Integer teacherId) {
        return teacherService.getById(teacherId);
    }

    @PatchMapping(value = "/{teacherId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Partially update teacher profile")
    public TeacherResponse update(
            @PathVariable Integer teacherId,
            @Valid @RequestBody UpdateTeacherRequest request
    ) {
        return teacherService.update(teacherId, request);
    }

    @DeleteMapping("/{teacherId}")
    @Operation(summary = "Soft delete a teacher", description = "Marks teacher status as INACTIVE instead of deleting the record.")
    public ResponseEntity<Void> softDelete(@PathVariable Integer teacherId) {
        teacherService.softDelete(teacherId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{teacherId}/assignments", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Assign a teacher to a subject in a class")
    public ResponseEntity<SubjectAllocationSummary> assignSubject(
            @PathVariable Integer teacherId,
            @Valid @RequestBody AssignSubjectRequest request
    ) {
        SubjectAllocationSummary created = teacherAssignmentService.assignSubject(teacherId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{assignmentId}")
                .buildAndExpand(created.assignmentId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @DeleteMapping("/{teacherId}/assignments/{assignmentId}")
    @Operation(summary = "Remove a teacher subject assignment")
    public ResponseEntity<Void> removeAssignment(
            @PathVariable Integer teacherId,
            @PathVariable Integer assignmentId
    ) {
        teacherAssignmentService.removeSubjectAssignment(teacherId, assignmentId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/{teacherId}/assignments", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "List class-teacher and subject assignments for a teacher")
    public TeacherAssignmentsResponse getAssignments(
            @PathVariable Integer teacherId,
            @RequestParam(required = false) String academicYear
    ) {
        return teacherAssignmentService.getAssignmentsForTeacher(teacherId, academicYear);
    }
}

package com.demo.modelschool.student.internal.controller;

import com.demo.modelschool.student.internal.entity.*;
import com.demo.modelschool.student.internal.repository.*;
import com.demo.modelschool.student.internal.dto.*;
import com.demo.modelschool.student.internal.service.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/students/{studentId}/guardians")
@RequiredArgsConstructor
@Tag(name = "Students", description = "Student profile and guardian link APIs")
public class StudentGuardianController {

    private final StudentGuardianService studentGuardianService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Link a guardian to a student",
            description = "Links an existing guardian (by guardianId) or creates a new guardian and links it with the given relationshipName."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Guardian linked",
                    content = @Content(schema = @Schema(implementation = GuardianResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Student, guardian, or relationship not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Guardian already exists or already linked",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<GuardianResponse> addGuardian(
            @PathVariable Integer studentId,
            @Valid @RequestBody AddGuardianRequest request
    ) {
        GuardianResponse response = studentGuardianService.addGuardian(studentId, request);
        URI location = URI.create("/api/v1/students/" + studentId + "/guardians/" + response.guardianId());
        return ResponseEntity.created(location).body(response);
    }

    @PatchMapping(value = "/{guardianId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Update guardian relationship", description = "Updates relationshipName for a linked guardian.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Relationship updated",
                    content = @Content(schema = @Schema(implementation = GuardianResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Guardian link or relationship not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public GuardianResponse updateRelationship(
            @PathVariable Integer studentId,
            @PathVariable Integer guardianId,
            @Valid @RequestBody UpdateGuardianRelationshipRequest request
    ) {
        return studentGuardianService.updateRelationship(studentId, guardianId, request);
    }

    @DeleteMapping("/{guardianId}")
    @Operation(summary = "Unlink guardian from student", description = "Removes the student_guardian link (does not delete the guardian record itself).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Guardian unlinked"),
            @ApiResponse(responseCode = "404", description = "Guardian link not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> unlinkGuardian(
            @PathVariable Integer studentId,
            @PathVariable Integer guardianId
    ) {
        studentGuardianService.unlinkGuardian(studentId, guardianId);
        return ResponseEntity.noContent().build();
    }
}

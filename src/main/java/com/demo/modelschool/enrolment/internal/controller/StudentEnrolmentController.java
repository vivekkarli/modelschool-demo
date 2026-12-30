package com.demo.modelschool.enrolment.internal.controller;

import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse;
import com.demo.modelschool.enrolment.internal.dto.ReEnrolRequest;
import com.demo.modelschool.enrolment.internal.dto.StudentEnrolmentsResponse;
import com.demo.modelschool.enrolment.internal.dto.TransferEnrolmentRequest;
import com.demo.modelschool.enrolment.internal.service.EnrolmentQueryService;
import com.demo.modelschool.enrolment.internal.service.EnrolmentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/students/{studentId}/enrolments")
@RequiredArgsConstructor
@Tag(name = "Enrolments", description = "Student admission and enrolment APIs")
public class StudentEnrolmentController {

    private final EnrolmentQueryService enrolmentQueryService;
    private final EnrolmentService enrolmentService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Re-enrol / promote an existing student",
            description = "Creates a new academic-year enrolment for an existing student, reusing their profile and guardians. Supports optional activities, scholarships, and fee overrides/initial payment."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Student re-enrolled successfully",
                    content = @Content(schema = @Schema(implementation = EnrolmentResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Student, academic year, class, activity, or scholarship not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Student already enrolled in that year or target class full",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Year mismatch, missing fee structure, negative fee, or overpayment",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EnrolmentResponse> reEnrol(
            @PathVariable Integer studentId,
            @Valid @RequestBody ReEnrolRequest request
    ) {
        EnrolmentResponse response = enrolmentService.reEnrol(studentId, request);
        URI location = URI.create("/api/v1/students/" + studentId
                + "/enrolments/" + response.studentClass().academicYear());
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Get student enrolment history",
            description = "Returns the student profile, guardians, and multi-year enrolments (optionally filtered by academicYear)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Enrolment history retrieved",
                    content = @Content(schema = @Schema(implementation = StudentEnrolmentsResponse.class))),
            @ApiResponse(responseCode = "404", description = "Student not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public StudentEnrolmentsResponse getHistory(
            @PathVariable Integer studentId,
            @Parameter(example = "2026-27") @RequestParam(required = false) String academicYear
    ) {
        return enrolmentQueryService.getStudentEnrolments(studentId, academicYear);
    }

    @GetMapping(value = "/{academicYear}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Get single-year enrolment details",
            description = "Returns full enrolment, guardian, activity, scholarship, fee, and readiness details for a student in a specific academic year."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Enrolment found",
                    content = @Content(schema = @Schema(implementation = EnrolmentResponse.class))),
            @ApiResponse(responseCode = "404", description = "Student or enrolment not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public EnrolmentResponse getSingle(
            @PathVariable Integer studentId,
            @PathVariable String academicYear
    ) {
        return enrolmentQueryService.getSingleEnrolment(studentId, academicYear);
    }

    @PutMapping(value = "/{academicYear}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Transfer student to another standard or section",
            description = "Moves an enrolled student to a different class within the same academic year after checking capacity. Optionally recalculates student_fee.total_fees when recalculateFee=true and standardId changes."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Student transferred successfully",
                    content = @Content(schema = @Schema(implementation = EnrolmentResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Enrolment or target class not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Target class is at capacity",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Recalculated fee invalid or below already paid amount",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public EnrolmentResponse transfer(
            @PathVariable Integer studentId,
            @PathVariable String academicYear,
            @Valid @RequestBody TransferEnrolmentRequest request
    ) {
        return enrolmentService.transfer(studentId, academicYear, request);
    }
}

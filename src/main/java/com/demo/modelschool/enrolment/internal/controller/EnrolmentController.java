package com.demo.modelschool.enrolment.internal.controller;

import com.demo.modelschool.enrolment.internal.entity.*;
import com.demo.modelschool.enrolment.internal.repository.*;
import com.demo.modelschool.enrolment.internal.dto.*;
import com.demo.modelschool.enrolment.internal.service.*;

import com.demo.modelschool.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/enrolments")
@RequiredArgsConstructor
@Tag(name = "Enrolments", description = "Student admission and enrolment APIs")
public class EnrolmentController {

    private final EnrolmentService enrolmentService;
    private final EnrolmentQueryService enrolmentQueryService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Enrol a new student",
            description = "Supports quick enrolment (student + class only) or full enrolment (with guardians, activities, scholarships, and fee overrides/initial payment). Always creates a student_fee ledger immediately."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Student enrolled successfully",
                    content = @Content(schema = @Schema(implementation = EnrolmentResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error or malformed JSON",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Referenced academic year, class, activity, scholarship, guardian, or relationship not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Classroom full or duplicate guardian",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Business rule violation (year mismatch, missing fee structure, negative fee, or overpayment)",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EnrolmentResponse> enrol(@Valid @RequestBody EnrolmentRequest request) {
        EnrolmentResponse response = enrolmentService.enrol(request);
        URI location = URI.create("/api/v1/students/" + response.studentId()
                + "/enrolments/" + response.studentClass().academicYear());
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "List enrolments (Principal dashboard)",
            description = "Returns a paginated list of enrolments with optional filters by academic year, standard, section, and incomplete onboarding status."
    )
    @ApiResponse(responseCode = "200", description = "Paginated enrolment list")
    public PageResponse<EnrolmentSummaryResponse> search(
            @Parameter(example = "2026-27") @RequestParam(required = false) String academicYear,
            @Parameter(example = "3") @RequestParam(required = false) Integer standardId,
            @Parameter(example = "A") @RequestParam(required = false) String section,
            @Parameter(description = "When true, returns only enrolments missing guardian details or fee ledger.")
            @RequestParam(defaultValue = "false") boolean incompleteOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Pageable pageable = PageRequest.of(
                safePage, safeSize,
                Sort.by(Sort.Order.desc("id.academicYear"), Sort.Order.asc("id.studentId"))
        );
        return enrolmentQueryService.searchEnrolments(academicYear, standardId, section, incompleteOnly, pageable);
    }
}

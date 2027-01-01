package com.demo.modelschool.enrolment.internal.controller;

import com.demo.modelschool.enrolment.internal.entity.*;
import com.demo.modelschool.enrolment.internal.repository.*;
import com.demo.modelschool.enrolment.internal.dto.*;
import com.demo.modelschool.enrolment.internal.service.*;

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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/students/{studentId}/enrolments/{academicYear}")
@RequiredArgsConstructor
@Tag(name = "Enrolments", description = "Student admission and enrolment APIs")
public class EnrolmentAddOnController {

    private final EnrolmentAddOnService enrolmentAddOnService;

    @PostMapping(value = "/activities", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Add activities to an enrolment",
            description = "Adds one or more activities matching the academic year. Set recalculateFee=true to update student_fee.total_fees."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Activities added",
                    content = @Content(schema = @Schema(implementation = EnrolmentResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Enrolment or activity not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Activity already enrolled",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Year mismatch or invalid recalculated fee",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public EnrolmentResponse addActivities(
            @PathVariable Integer studentId,
            @PathVariable String academicYear,
            @Valid @RequestBody AddActivitiesRequest request
    ) {
        return enrolmentAddOnService.addActivities(studentId, academicYear, request);
    }

    @DeleteMapping("/activities/{activityId}")
    @Operation(
            summary = "Remove an activity from an enrolment",
            description = "Removes an enrolled activity. Set recalculateFee=true to update student_fee.total_fees."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Activity removed"),
            @ApiResponse(responseCode = "404", description = "Enrolment or activity link not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Recalculated fee below already paid amount",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> removeActivity(
            @PathVariable Integer studentId,
            @PathVariable String academicYear,
            @PathVariable Integer activityId,
            @Parameter(description = "Recalculate student_fee.total_fees after removing activity.")
            @RequestParam(defaultValue = "false") boolean recalculateFee
    ) {
        enrolmentAddOnService.removeActivity(studentId, academicYear, activityId, recalculateFee);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/scholarships", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Award scholarships to an enrolment",
            description = "Awards one or more scholarships matching the academic year. Set recalculateFee=true to update student_fee.total_fees."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Scholarships awarded",
                    content = @Content(schema = @Schema(implementation = EnrolmentResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Enrolment or scholarship not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Scholarship already awarded",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Year mismatch or invalid recalculated fee",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public EnrolmentResponse addScholarships(
            @PathVariable Integer studentId,
            @PathVariable String academicYear,
            @Valid @RequestBody AddScholarshipsRequest request
    ) {
        return enrolmentAddOnService.addScholarships(studentId, academicYear, request);
    }

    @DeleteMapping("/scholarships/{scholarshipId}")
    @Operation(
            summary = "Revoke a scholarship from an enrolment",
            description = "Removes an awarded scholarship. Set recalculateFee=true to update student_fee.total_fees."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Scholarship revoked"),
            @ApiResponse(responseCode = "404", description = "Enrolment or scholarship link not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Recalculated fee below already paid amount",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> removeScholarship(
            @PathVariable Integer studentId,
            @PathVariable String academicYear,
            @PathVariable Integer scholarshipId,
            @Parameter(description = "Recalculate student_fee.total_fees after revoking scholarship.")
            @RequestParam(defaultValue = "false") boolean recalculateFee
    ) {
        enrolmentAddOnService.removeScholarship(studentId, academicYear, scholarshipId, recalculateFee);
        return ResponseEntity.noContent().build();
    }
}

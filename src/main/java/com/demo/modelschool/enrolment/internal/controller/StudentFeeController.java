package com.demo.modelschool.enrolment.internal.controller;

import com.demo.modelschool.enrolment.internal.dto.EnrolmentResponse.FeeSummary;
import com.demo.modelschool.enrolment.internal.dto.RecordInstalmentRequest;
import com.demo.modelschool.enrolment.internal.dto.UpdateFeeRequest;
import com.demo.modelschool.enrolment.internal.service.FeeService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/students/{studentId}/enrolments/{academicYear}/fee")
@RequiredArgsConstructor
@Tag(name = "Fees", description = "Fee ledger, instalment payment, and pending fee report APIs")
public class StudentFeeController {

    private final FeeService feeService;

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Get fee ledger and instalments",
            description = "Returns the student's fee ledger, recorded instalments, and computed totalPaid, dueAmount, and isCleared."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Fee ledger retrieved",
                    content = @Content(schema = @Schema(implementation = FeeSummary.class))),
            @ApiResponse(responseCode = "404", description = "Enrolment or fee ledger not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public FeeSummary getFee(
            @PathVariable Integer studentId,
            @PathVariable String academicYear
    ) {
        return feeService.getFee(studentId, academicYear);
    }

    @PutMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Recalculate or override fee total",
            description = "If totalFees is omitted, recalculates from standard fee + activities - scholarships. If provided, applies a manual override with audit remarks."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Fee updated",
                    content = @Content(schema = @Schema(implementation = FeeSummary.class))),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Enrolment or fee ledger not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Fee below already paid amount, negative total, or missing fee structure",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public FeeSummary updateFee(
            @PathVariable Integer studentId,
            @PathVariable String academicYear,
            @Valid @RequestBody UpdateFeeRequest request
    ) {
        return feeService.updateFee(studentId, academicYear, request);
    }

    @PostMapping(value = "/instalments", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Record a fee instalment payment",
            description = "Locks the fee ledger, auto-assigns the next instalment_no, rejects overpayment, and clears nextInstalmentOn when paid in full."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Instalment recorded",
                    content = @Content(schema = @Schema(implementation = FeeSummary.class))),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Enrolment or fee ledger not found",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Fee already cleared or overpayment",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<FeeSummary> recordInstalment(
            @PathVariable Integer studentId,
            @PathVariable String academicYear,
            @Valid @RequestBody RecordInstalmentRequest request
    ) {
        FeeSummary summary = feeService.recordInstalment(studentId, academicYear, request);
        URI location = URI.create("/api/v1/students/" + studentId + "/enrolments/" + academicYear + "/fee");
        return ResponseEntity.created(location).body(summary);
    }
}

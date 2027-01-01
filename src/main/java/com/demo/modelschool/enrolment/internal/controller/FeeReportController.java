package com.demo.modelschool.enrolment.internal.controller;

import com.demo.modelschool.common.PageResponse;
import com.demo.modelschool.enrolment.internal.dto.PendingFeeSummaryResponse;
import com.demo.modelschool.enrolment.internal.service.FeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/fees")
@RequiredArgsConstructor
@Tag(name = "Fees", description = "Fee ledger, instalment payment, and pending fee report APIs")
public class FeeReportController {

    private final FeeService feeService;

    @GetMapping(value = "/pending", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Pending / overdue fees report",
            description = "Returns a paginated list of fee ledgers with an outstanding balance (> 0), optionally filtered by academicYear and overdueOnly."
    )
    @ApiResponse(responseCode = "200", description = "Pending fees retrieved")
    public PageResponse<PendingFeeSummaryResponse> getPendingFees(
            @Parameter(example = "2026-27") @RequestParam(required = false) String academicYear,
            @Parameter(description = "When true, returns only ledgers whose nextInstalmentOn date is before today.")
            @RequestParam(defaultValue = "false") boolean overdueOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Pageable pageable = PageRequest.of(
                safePage, safeSize,
                Sort.by(Sort.Order.asc("nextInstalmentOn"), Sort.Order.asc("id"))
        );
        return feeService.searchPendingFees(academicYear, overdueOnly, pageable);
    }
}

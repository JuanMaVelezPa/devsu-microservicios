package dev.jotaeme.eventbank.account.api.controller;

import dev.jotaeme.eventbank.account.api.context.CorrelationContext;
import dev.jotaeme.eventbank.account.api.dto.ApiResponse;
import dev.jotaeme.eventbank.account.api.dto.ReportResponse;
import dev.jotaeme.eventbank.account.api.mapper.ReportApiMapper;
import dev.jotaeme.eventbank.account.application.ReportApplicationService;
import dev.jotaeme.eventbank.account.application.dto.ReportQuery;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "Reports", description = "Account statement by customer and date range.")
public class ReportController {

    private final ReportApplicationService reportService;

    public ReportController(ReportApplicationService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    @Operation(
            summary = "Generate an account statement",
            description = """
                    Returns the accounts of the customer whose name matches exactly (case-sensitive, trimmed),
                    with their current balance and their transactions in the range [from, to],
                    in chronological order.
                    """)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Report generated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "VALIDATION_ERROR - invalid date range"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "CUSTOMER_NOT_FOUND - no match in customer_reference")
    })
    public ApiResponse<ReportResponse> generate(
            @Parameter(description = "Start of the range (inclusive)", example = "2022-02-01", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "End of the range (inclusive)", example = "2022-02-28", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "Exact customer name (case-sensitive; surrounding spaces are ignored)", example = "Marianela Montalvo", required = true)
            @RequestParam String customerName) {
        ReportResponse response = ReportApiMapper.toResponse(
                reportService.generate(new ReportQuery(from, to, customerName)));
        return ApiResponse.success(response, CorrelationContext.get());
    }
}

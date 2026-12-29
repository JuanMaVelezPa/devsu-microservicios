package dev.jotaeme.eventbank.account.api.controller;

import dev.jotaeme.eventbank.account.api.context.CorrelationContext;
import dev.jotaeme.eventbank.account.api.dto.ApiResponse;
import dev.jotaeme.eventbank.account.api.dto.PageResponse;
import dev.jotaeme.eventbank.account.api.dto.TransactionRequest;
import dev.jotaeme.eventbank.account.api.dto.TransactionResponse;
import dev.jotaeme.eventbank.account.api.mapper.TransactionApiMapper;
import dev.jotaeme.eventbank.account.application.TransactionApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
@Tag(name = "Transactions", description = "Deposits and withdrawals. The account and its customer must be active.")
public class TransactionController {

    private final TransactionApplicationService transactionService;

    public TransactionController(TransactionApplicationService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    @Operation(
            summary = "Register a transaction",
            description = """
                    Applies a deposit (amount > 0) or a withdrawal (amount < 0) to the given account,
                    updates its balance and stores the transaction. If the withdrawal exceeds the balance,
                    it returns 422 with error.code = INSUFFICIENT_FUNDS. The account and its customer must be active.
                    """)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Transaction registered"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "VALIDATION_ERROR - amount is 0, or another field is invalid"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "ACCOUNT_NOT_FOUND"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "422", description = "INSUFFICIENT_FUNDS, ACCOUNT_INACTIVE or CUSTOMER_INACTIVE")
    })
    public ResponseEntity<ApiResponse<TransactionResponse>> register(@Valid @RequestBody TransactionRequest request) {
        TransactionResponse response = TransactionApiMapper.toResponse(
                transactionService.register(TransactionApiMapper.toCommand(request)));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, CorrelationContext.get()));
    }

    @GetMapping
    @Operation(summary = "List transactions")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "One page of results"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "VALIDATION_ERROR")
    })
    public ApiResponse<PageResponse<TransactionResponse>> list(
            @Parameter(example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(example = "20") @RequestParam(defaultValue = "20") int size) {
        transactionService.validatePagination(page, size);
        return ApiResponse.success(
                TransactionApiMapper.toPageResponse(transactionService.list(page, size)),
                CorrelationContext.get());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a transaction by ID")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Transaction found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "TRANSACTION_NOT_FOUND")
    })
    public ApiResponse<TransactionResponse> getById(
            @Parameter(example = "1") @PathVariable Long id) {
        return ApiResponse.success(
                TransactionApiMapper.toResponse(transactionService.getById(id)),
                CorrelationContext.get());
    }
}

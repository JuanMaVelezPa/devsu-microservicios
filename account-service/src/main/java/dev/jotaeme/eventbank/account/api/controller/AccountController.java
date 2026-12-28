package dev.jotaeme.eventbank.account.api.controller;

import dev.jotaeme.eventbank.account.api.context.CorrelationContext;
import dev.jotaeme.eventbank.account.api.dto.AccountRequest;
import dev.jotaeme.eventbank.account.api.dto.AccountResponse;
import dev.jotaeme.eventbank.account.api.dto.AccountUpdateRequest;
import dev.jotaeme.eventbank.account.api.dto.ApiResponse;
import dev.jotaeme.eventbank.account.api.dto.PageResponse;
import dev.jotaeme.eventbank.account.api.mapper.AccountApiMapper;
import dev.jotaeme.eventbank.account.application.AccountApplicationService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
@Tag(name = "Accounts", description = "Create, read and update bank accounts. The customer must already be synced through Kafka.")
public class AccountController {

    private final AccountApplicationService accountService;

    public AccountController(AccountApplicationService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    @Operation(summary = "Create an account", description = "Checks that customerId exists in customer_reference and is active.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Account created"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "VALIDATION_ERROR"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "CUSTOMER_NOT_FOUND - not synced from Kafka"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "ACCOUNT_DUPLICATE - accountNumber already exists"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "CUSTOMER_INACTIVE")
    })
    public ResponseEntity<ApiResponse<AccountResponse>> create(@Valid @RequestBody AccountRequest request) {
        AccountResponse response = AccountApiMapper.toResponse(
                accountService.create(AccountApiMapper.toCommand(request)));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, CorrelationContext.get()));
    }

    @GetMapping
    @Operation(summary = "List accounts", description = "Pagination: page (zero-based), size (default 20, max 100).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "One page of results"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "VALIDATION_ERROR")
    })
    public ApiResponse<PageResponse<AccountResponse>> list(
            @Parameter(example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(example = "20") @RequestParam(defaultValue = "20") int size) {
        accountService.validatePagination(page, size);
        return ApiResponse.success(
                AccountApiMapper.toPageResponse(accountService.list(page, size)),
                CorrelationContext.get());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an account by ID")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Account found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "ACCOUNT_NOT_FOUND")
    })
    public ApiResponse<AccountResponse> getById(
            @Parameter(example = "1") @PathVariable Long id) {
        return ApiResponse.success(
                AccountApiMapper.toResponse(accountService.getById(id)),
                CorrelationContext.get());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an account", description = "Changes accountType and status.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Account updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "VALIDATION_ERROR"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "ACCOUNT_NOT_FOUND")
    })
    public ApiResponse<AccountResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody AccountUpdateRequest request) {
        return ApiResponse.success(
                AccountApiMapper.toResponse(
                        accountService.update(id, AccountApiMapper.toUpdateCommand(request))),
                CorrelationContext.get());
    }
}

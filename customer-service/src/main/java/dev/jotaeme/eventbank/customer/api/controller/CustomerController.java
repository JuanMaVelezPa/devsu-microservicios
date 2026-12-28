package dev.jotaeme.eventbank.customer.api.controller;

import dev.jotaeme.eventbank.customer.api.context.CorrelationContext;
import dev.jotaeme.eventbank.customer.api.dto.ApiResponse;
import dev.jotaeme.eventbank.customer.api.dto.CustomerRequest;
import dev.jotaeme.eventbank.customer.api.dto.CustomerResponse;
import dev.jotaeme.eventbank.customer.api.dto.PageResponse;
import dev.jotaeme.eventbank.customer.api.mapper.CustomerApiMapper;
import dev.jotaeme.eventbank.customer.application.CustomerApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
@Tag(name = "Customers", description = "Customer CRUD. DELETE is a soft delete (active=false).")
public class CustomerController {

    private final CustomerApplicationService customerService;

    public CustomerController(CustomerApplicationService customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    @Operation(summary = "Create a customer", description = "Stores the customer, hashes the password and adds a CustomerCreated event to the outbox.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Customer created"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "VALIDATION_ERROR"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "CUSTOMER_DUPLICATE - identification already exists")
    })
    public ResponseEntity<ApiResponse<CustomerResponse>> create(@Valid @RequestBody CustomerRequest request) {
        CustomerResponse response = CustomerApiMapper.toResponse(
                customerService.create(CustomerApiMapper.toCommand(request)));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, CorrelationContext.get()));
    }

    @GetMapping
    @Operation(summary = "List customers", description = "Pagination: page (zero-based), size (default 20, max 100).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "One page of results"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "VALIDATION_ERROR - invalid page or size")
    })
    public ApiResponse<PageResponse<CustomerResponse>> list(
            @Parameter(description = "Page number (zero-based)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Items per page (max 100)", example = "20")
            @RequestParam(defaultValue = "20") int size) {
        customerService.validatePagination(page, size);
        return ApiResponse.success(
                CustomerApiMapper.toPageResponse(customerService.list(page, size)),
                CorrelationContext.get());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a customer by ID")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Customer found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "CUSTOMER_NOT_FOUND")
    })
    public ApiResponse<CustomerResponse> getById(
            @Parameter(description = "Customer ID", example = "1")
            @PathVariable Long id) {
        return ApiResponse.success(
                CustomerApiMapper.toResponse(customerService.getById(id)),
                CorrelationContext.get());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a customer", description = "Updates the customer and adds a CustomerUpdated event to the outbox.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Customer updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "VALIDATION_ERROR"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "CUSTOMER_NOT_FOUND"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "CUSTOMER_DUPLICATE")
    })
    public ApiResponse<CustomerResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody CustomerRequest request) {
        return ApiResponse.success(
                CustomerApiMapper.toResponse(customerService.update(id, CustomerApiMapper.toCommand(request))),
                CorrelationContext.get());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate a customer", description = "Sets active=false and adds a CustomerDeleted event to the outbox.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Customer deactivated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "CUSTOMER_NOT_FOUND")
    })
    public ApiResponse<CustomerResponse> delete(@PathVariable Long id) {
        return ApiResponse.success(
                CustomerApiMapper.toResponse(customerService.deleteLogical(id)),
                CorrelationContext.get());
    }
}

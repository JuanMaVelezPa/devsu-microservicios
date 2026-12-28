package dev.jotaeme.eventbank.customer.api.exception;

import dev.jotaeme.eventbank.customer.api.context.CorrelationContext;
import dev.jotaeme.eventbank.customer.api.dto.ApiResponse;
import dev.jotaeme.eventbank.customer.domain.exception.DomainException;
import dev.jotaeme.eventbank.customer.domain.exception.DuplicateCustomerException;
import dev.jotaeme.eventbank.customer.domain.exception.ResourceNotFoundException;
import jakarta.servlet.ServletException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String UNIQUE_VIOLATION = "23505";

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleResourceNotFound(ResourceNotFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, ex);
    }

    @ExceptionHandler(DuplicateCustomerException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicateCustomer(DuplicateCustomerException ex) {
        return buildError(HttpStatus.CONFLICT, ex);
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ApiResponse<Void>> handleDomainException(DomainException ex) {
        return buildError(HttpStatus.UNPROCESSABLE_CONTENT, ex);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        return validationError(ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(DataIntegrityViolationException ex) {
        // Two simultaneous requests can both pass the duplicate check of the service
        if (NestedExceptionUtils.getMostSpecificCause(ex) instanceof SQLException cause
                && UNIQUE_VIOLATION.equals(cause.getSQLState())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ApiResponse.error("CUSTOMER_DUPLICATE", "Identification already exists", CorrelationContext.get()));
        }
        return handleUnexpected(ex);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("Validation failed");
        return validationError(message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return validationError("Malformed or invalid request body");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return validationError(ex.getName() + ": has an invalid value");
    }

    /**
     * Client errors that Spring MVC detects: unknown URL, unsupported method or content type, missing parameter.
     */
    @ExceptionHandler(ServletException.class)
    public ResponseEntity<ApiResponse<Void>> handleServletException(ServletException ex) {
        if (!(ex instanceof ErrorResponse error) || !error.getStatusCode().is4xxClientError()) {
            return handleUnexpected(ex);
        }
        HttpStatus status = HttpStatus.valueOf(error.getStatusCode().value());
        String message = error.getBody().getDetail();
        if (status == HttpStatus.BAD_REQUEST) {
            return validationError(message);
        }
        if (status == HttpStatus.NOT_FOUND) {
            message = "Resource not found";
        }
        return ResponseEntity.status(status)
                .headers(error.getHeaders())
                .body(ApiResponse.error(status.name(), message, CorrelationContext.get()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("INTERNAL_ERROR", "Internal server error", CorrelationContext.get()));
    }

    private ResponseEntity<ApiResponse<Void>> validationError(String message) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("VALIDATION_ERROR", message, CorrelationContext.get()));
    }

    private ResponseEntity<ApiResponse<Void>> buildError(HttpStatus status, DomainException ex) {
        return ResponseEntity.status(status)
                .body(ApiResponse.error(ex.getCode(), ex.getMessage(), CorrelationContext.get()));
    }
}

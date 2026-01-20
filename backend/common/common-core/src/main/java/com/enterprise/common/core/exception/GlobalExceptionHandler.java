package com.enterprise.common.core.exception;

import com.enterprise.common.core.domain.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.stream.Collectors;

/**
 * Global exception handler for unified API error responses
 * 
 * @author MindFlow
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ==================== Business Exceptions ====================

    /**
     * Handle business exceptions
     */
    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.OK)
    public R<?> handleBusinessException(BusinessException e, HttpServletRequest request) {
        log.warn("Business exception at [{}] {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
        return R.error(e.getCode(), e.getMessage());
    }

    // ==================== Authentication & Authorization ====================

    /**
     * Handle authentication exceptions (401)
     */
    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public R<?> handleAuthenticationException(AuthenticationException e, HttpServletRequest request) {
        log.warn("Authentication failed at [{}] {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
        return R.error(401, "Authentication failed: " + e.getMessage());
    }

    /**
     * Handle access denied exceptions (403)
     */
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public R<?> handleAccessDeniedException(AccessDeniedException e, HttpServletRequest request) {
        log.warn("Access denied at [{}] {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
        return R.error(403, "Access denied: You don't have permission to access this resource");
    }

    // ==================== Validation Exceptions ====================

    /**
     * Handle @Valid validation exceptions on @RequestBody
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<?> handleValidationException(MethodArgumentNotValidException e, HttpServletRequest request) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("Validation failed at [{}] {}: {}", request.getMethod(), request.getRequestURI(), message);
        return R.error(400, "Validation failed: " + message);
    }

    /**
     * Handle @Valid validation exceptions on form data
     */
    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<?> handleBindException(BindException e, HttpServletRequest request) {
        String message = e.getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("Bind exception at [{}] {}: {}", request.getMethod(), request.getRequestURI(), message);
        return R.error(400, "Validation failed: " + message);
    }

    /**
     * Handle @Validated validation exceptions on path/query parameters
     */
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<?> handleConstraintViolationException(ConstraintViolationException e, HttpServletRequest request) {
        String message = e.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining("; "));
        log.warn("Constraint violation at [{}] {}: {}", request.getMethod(), request.getRequestURI(), message);
        return R.error(400, "Validation failed: " + message);
    }

    /**
     * Handle missing request parameters
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<?> handleMissingServletRequestParameterException(MissingServletRequestParameterException e, HttpServletRequest request) {
        log.warn("Missing parameter at [{}] {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
        return R.error(400, "Missing required parameter: " + e.getParameterName());
    }

    /**
     * Handle type mismatch exceptions
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<?> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException e, HttpServletRequest request) {
        log.warn("Type mismatch at [{}] {}: parameter '{}' should be of type {}", 
                request.getMethod(), request.getRequestURI(), e.getName(), e.getRequiredType());
        return R.error(400, "Parameter type mismatch: '" + e.getName() + "' should be " + e.getRequiredType().getSimpleName());
    }

    /**
     * Handle illegal argument exceptions
     */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<?> handleIllegalArgumentException(IllegalArgumentException e, HttpServletRequest request) {
        log.warn("Illegal argument at [{}] {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
        return R.error(400, e.getMessage());
    }

    // ==================== HTTP Exceptions ====================

    /**
     * Handle unsupported HTTP method
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public R<?> handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException e, HttpServletRequest request) {
        log.warn("Method not allowed at [{}] {}: supported methods are {}", 
                request.getMethod(), request.getRequestURI(), e.getSupportedHttpMethods());
        return R.error(405, "HTTP method '" + e.getMethod() + "' not supported");
    }

    /**
     * Handle unsupported media type
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    @ResponseStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    public R<?> handleHttpMediaTypeNotSupportedException(HttpMediaTypeNotSupportedException e, HttpServletRequest request) {
        log.warn("Media type not supported at [{}] {}: {}", request.getMethod(), request.getRequestURI(), e.getContentType());
        return R.error(415, "Media type '" + e.getContentType() + "' not supported");
    }

    /**
     * Handle malformed JSON request body
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<?> handleHttpMessageNotReadableException(HttpMessageNotReadableException e, HttpServletRequest request) {
        log.warn("Message not readable at [{}] {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
        return R.error(400, "Malformed JSON request body");
    }

    /**
     * Handle 404 not found
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public R<?> handleNoHandlerFoundException(NoHandlerFoundException e, HttpServletRequest request) {
        log.warn("No handler found: [{}] {}", e.getHttpMethod(), e.getRequestURL());
        return R.error(404, "Resource not found: " + e.getRequestURL());
    }

    // ==================== File Upload Exceptions ====================

    /**
     * Handle file size exceeded
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public R<?> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException e, HttpServletRequest request) {
        log.warn("File size exceeded at [{}] {}: max allowed size is {}", 
                request.getMethod(), request.getRequestURI(), e.getMaxUploadSize());
        return R.error(413, "File size exceeds maximum allowed size");
    }

    // ==================== Database Exceptions ====================

    /**
     * Handle database constraint violations (duplicate key, foreign key, etc.)
     */
    @ExceptionHandler(SQLIntegrityConstraintViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public R<?> handleSQLIntegrityConstraintViolationException(SQLIntegrityConstraintViolationException e, HttpServletRequest request) {
        log.error("Database constraint violation at [{}] {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
        if (e.getMessage().contains("Duplicate entry")) {
            return R.error(409, "Data already exists, please check for duplicates");
        }
        return R.error(409, "Database constraint violation");
    }

    // ==================== Fallback Handler ====================

    /**
     * Handle all other unexpected exceptions
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public R<?> handleException(Exception e, HttpServletRequest request) {
        log.error("Unexpected error at [{}] {}: ", request.getMethod(), request.getRequestURI(), e);
        // Don't expose internal error details in production
        return R.error(500, "Internal server error. Please contact administrator if the problem persists.");
    }
}

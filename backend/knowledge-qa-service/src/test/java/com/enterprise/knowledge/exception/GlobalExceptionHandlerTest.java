package com.enterprise.knowledge.exception;

import com.enterprise.common.core.domain.R;
import com.enterprise.common.core.exception.BusinessException;
import com.enterprise.common.core.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for GlobalExceptionHandler
 */
@DisplayName("GlobalExceptionHandler Unit Tests")
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");
        request.setMethod("POST");
    }

    @Test
    @DisplayName("Should handle BusinessException with custom code")
    void handleBusinessException_ReturnsCustomCode() {
        // Given
        BusinessException exception = new BusinessException(400, "Invalid request");

        // When
        R<?> result = handler.handleBusinessException(exception, request);

        // Then
        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Invalid request");
    }

    @Test
    @DisplayName("Should handle AccessDeniedException with 403")
    void handleAccessDeniedException_Returns403() {
        // Given
        AccessDeniedException exception = new AccessDeniedException("Access denied");

        // When
        R<?> result = handler.handleAccessDeniedException(exception, request);

        // Then
        assertThat(result.getCode()).isEqualTo(403);
        assertThat(result.getMessage()).contains("Access denied");
    }

    @Test
    @DisplayName("Should handle IllegalArgumentException with 400")
    void handleIllegalArgumentException_Returns400() {
        // Given
        IllegalArgumentException exception = new IllegalArgumentException("Invalid argument");

        // When
        R<?> result = handler.handleIllegalArgumentException(exception, request);

        // Then
        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).isEqualTo("Invalid argument");
    }

    @Test
    @DisplayName("Should handle generic Exception with 500")
    void handleException_Returns500() {
        // Given
        Exception exception = new RuntimeException("Unexpected error");

        // When
        R<?> result = handler.handleException(exception, request);

        // Then
        assertThat(result.getCode()).isEqualTo(500);
        assertThat(result.getMessage()).contains("Internal server error");
    }

    @Test
    @DisplayName("Should handle validation exception with field errors")
    void handleValidationException_ReturnsFieldErrors() throws NoSuchMethodException {
        // Given
        Object target = new Object();
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(target, "target");
        bindingResult.addError(new FieldError("target", "field1", "must not be null"));
        bindingResult.addError(new FieldError("target", "field2", "must be positive"));

        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(
                null, bindingResult);

        // When
        R<?> result = handler.handleValidationException(exception, request);

        // Then
        assertThat(result.getCode()).isEqualTo(400);
        assertThat(result.getMessage()).contains("field1");
        assertThat(result.getMessage()).contains("field2");
    }
}

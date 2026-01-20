package com.enterprise.common.core.exception;

/**
 * Service unavailable exception (503)
 * Thrown when a dependent service is unavailable
 */
public class ServiceUnavailableException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public ServiceUnavailableException(String message) {
        super(503, message);
    }

    public ServiceUnavailableException(String serviceName, Throwable cause) {
        super(503, "Service unavailable: " + serviceName + " is currently unavailable", cause);
    }

    public ServiceUnavailableException() {
        super(503, "Service temporarily unavailable. Please try again later.");
    }
}

package com.enterprise.common.core.exception;

/**
 * Unauthorized exception (401)
 * Thrown when user authentication fails
 */
public class UnauthorizedException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public UnauthorizedException(String message) {
        super(401, message);
    }

    public UnauthorizedException() {
        super(401, "Unauthorized: Please login first");
    }
}

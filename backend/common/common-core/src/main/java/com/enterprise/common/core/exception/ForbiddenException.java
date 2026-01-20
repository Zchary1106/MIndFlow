package com.enterprise.common.core.exception;

/**
 * Forbidden exception (403)
 * Thrown when user lacks permission to access a resource
 */
public class ForbiddenException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public ForbiddenException(String message) {
        super(403, message);
    }

    public ForbiddenException() {
        super(403, "Forbidden: You don't have permission to access this resource");
    }
}

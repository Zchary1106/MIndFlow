package com.enterprise.common.core.exception;

/**
 * Not found exception (404)
 * Thrown when requested resource does not exist
 */
public class NotFoundException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public NotFoundException(String message) {
        super(404, message);
    }

    public NotFoundException(String resource, Object id) {
        super(404, resource + " not found with id: " + id);
    }

    public NotFoundException() {
        super(404, "Resource not found");
    }
}

package com.enterprise.common.core.exception;

/**
 * Duplicate exception (409)
 * Thrown when trying to create a resource that already exists
 */
public class DuplicateException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public DuplicateException(String message) {
        super(409, message);
    }

    public DuplicateException(String resource, String field, Object value) {
        super(409, resource + " already exists with " + field + ": " + value);
    }

    public DuplicateException() {
        super(409, "Resource already exists");
    }
}

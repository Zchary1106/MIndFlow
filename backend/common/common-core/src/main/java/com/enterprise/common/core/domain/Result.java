package com.enterprise.common.core.domain;

/**
 * Alias for R class - for compatibility
 * Use this or R<T> interchangeably for API responses
 *
 * @param <T> Data type
 */
public class Result<T> extends R<T> {

    private static final long serialVersionUID = 1L;

    /**
     * Success response with data
     */
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("Success");
        result.setData(data);
        result.setTimestamp(System.currentTimeMillis());
        return result;
    }

    /**
     * Success response without data
     */
    public static <T> Result<T> success() {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("Success");
        result.setTimestamp(System.currentTimeMillis());
        return result;
    }

    /**
     * Success response with custom message
     */
    public static <T> Result<T> success(String message, T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage(message);
        result.setData(data);
        result.setTimestamp(System.currentTimeMillis());
        return result;
    }

    /**
     * Error response with code and message
     */
    public static <T> Result<T> error(Integer code, String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        result.setTimestamp(System.currentTimeMillis());
        return result;
    }

    /**
     * Error response with default code
     */
    public static <T> Result<T> error(String message) {
        return error(500, message);
    }

    /**
     * Fail response (alias for error)
     */
    public static <T> Result<T> fail(String message) {
        return error(500, message);
    }

    /**
     * Fail response with code
     */
    public static <T> Result<T> fail(Integer code, String message) {
        return error(code, message);
    }
}

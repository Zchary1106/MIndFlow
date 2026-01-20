package com.enterprise.common.core.domain;

/**
 * Compatibility wrapper for API responses.
 * Mirrors {@link R} to avoid breaking existing imports.
 *
 * @param <T> data type
 */
public class ApiResult<T> extends R<T> {

    private static final long serialVersionUID = 1L;

    /** Success with data */
    public static <T> ApiResult<T> success(T data) {
        ApiResult<T> result = new ApiResult<>();
        result.setCode(200);
        result.setMessage("Success");
        result.setData(data);
        result.setTimestamp(System.currentTimeMillis());
        return result;
    }

    /** Success without data */
    public static <T> ApiResult<T> success() {
        ApiResult<T> result = new ApiResult<>();
        result.setCode(200);
        result.setMessage("Success");
        result.setTimestamp(System.currentTimeMillis());
        return result;
    }

    /** Success with custom message */
    public static <T> ApiResult<T> success(String message, T data) {
        ApiResult<T> result = new ApiResult<>();
        result.setCode(200);
        result.setMessage(message);
        result.setData(data);
        result.setTimestamp(System.currentTimeMillis());
        return result;
    }

    /** Error with code and message */
    public static <T> ApiResult<T> error(Integer code, String message) {
        ApiResult<T> result = new ApiResult<>();
        result.setCode(code);
        result.setMessage(message);
        result.setTimestamp(System.currentTimeMillis());
        return result;
    }

    /** Error with default code */
    public static <T> ApiResult<T> error(String message) {
        return error(500, message);
    }
}

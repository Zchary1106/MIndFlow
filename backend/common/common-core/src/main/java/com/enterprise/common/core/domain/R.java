package com.enterprise.common.core.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Generic API response wrapper
 *
 * @param <T> Data type
 */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class R<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Response code */
    private Integer code;

    /** Response message */
    private String message;

    /** Response data */
    private T data;

    /** Timestamp */
    private Long timestamp;

    private R(Integer code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = System.currentTimeMillis();
    }

    /**
     * Success response with data
     */
    public static <T> R<T> success(T data) {
        return new R<>(200, "Success", data);
    }

    /**
     * Success response with data (alias for success)
     */
    public static <T> R<T> ok(T data) {
        return success(data);
    }

    /**
     * Success response with custom message
     */
    public static <T> R<T> success(String message, T data) {
        return new R<>(200, message, data);
    }

    /**
     * Success response with custom message (alias for success)
     */
    public static <T> R<T> ok(String message, T data) {
        return success(message, data);
    }

    /**
     * Success response without data
     */
    public static <T> R<T> success() {
        return new R<>(200, "Success", null);
    }

    /**
     * Success response without data (alias for success)
     */
    public static <T> R<T> ok() {
        return success();
    }

    /**
     * Error response with code and message
     */
    public static <T> R<T> error(Integer code, String message) {
        return new R<>(code, message, null);
    }

    /**
     * Error response with default code
     */
    public static <T> R<T> error(String message) {
        return new R<>(500, message, null);
    }

    /**
     * Check if response is successful
     */
    public boolean isSuccess() {
        return this.code != null && this.code == 200;
    }
}

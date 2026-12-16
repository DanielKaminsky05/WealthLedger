package com.wealthledger.portfolio.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

/**
 * Consistent error body returned by {@link GlobalExceptionHandler}.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        String code,
        String message,
        List<FieldErrorItem> fieldErrors,
        String path,
        Instant timestamp
) {
    public static ApiError of(String code, String message, String path) {
        return new ApiError(code, message, null, path, Instant.now());
    }

    public static ApiError of(String code, String message, List<FieldErrorItem> fieldErrors, String path) {
        return new ApiError(code, message, fieldErrors, path, Instant.now());
    }

    public record FieldErrorItem(String field, String message) {
    }
}

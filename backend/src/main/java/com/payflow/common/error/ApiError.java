package com.payflow.common.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

/**
 * Consistent error envelope returned by all API endpoints (PRD 12.1 / 35).
 *
 * <p>{@code code} is a stable, language-neutral identifier that the Angular client
 * maps to a localized message. Stack traces are never exposed.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        Instant timestamp,
        int status,
        String code,
        String message,
        List<FieldError> errors,
        String traceId) {

    public record FieldError(String field, String code) {}

    public static ApiError of(int status, String code, String message, String traceId) {
        return new ApiError(Instant.now(), status, code, message, null, traceId);
    }

    public static ApiError of(int status, String code, String message,
                              List<FieldError> errors, String traceId) {
        return new ApiError(Instant.now(), status, code, message, errors, traceId);
    }
}
